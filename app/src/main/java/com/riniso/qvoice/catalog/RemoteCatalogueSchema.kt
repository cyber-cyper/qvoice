package com.riniso.qvoice.catalog

import com.riniso.qvoice.voices.BundledVoices
import com.riniso.qvoice.voices.EspeakData
import com.riniso.qvoice.voices.Gender
import com.riniso.qvoice.voices.LanguageConfig
import com.riniso.qvoice.voices.LicenseInfo
import com.riniso.qvoice.voices.Speaker
import com.riniso.qvoice.voices.VoiceFamily
import com.riniso.qvoice.voices.VoiceFiles
import com.riniso.qvoice.voices.VoiceManifest
import com.riniso.qvoice.voices.VoiceQuality
import java.net.URI
import java.util.Locale

/** A schema-valid but UNAUTHENTICATED candidate. Never publish, cache as trusted,
 * download from, or install based on this type. AuthenticatedCatalogue verifies signed
 * raw bytes before parsing; 31B3 must enforce monotonic versions and atomic publication. */
internal class UnauthenticatedCatalogue internal constructor(internal val catalogue: Catalog)

/** Remote schema 1 is intentionally narrower than legacy bundled/local parsing.
 * No active production caller in 31B2. Only reviewed download families and origin are
 * permitted. Expanding them requires an explicit client policy change. */
internal object RemoteCatalogueSchema {
    /** QVoice's own voice releases (D-069): voices-1, voices-2, ... never changed in place.
     * The only origin since every archive is in them (D-073). */
    private val OWN_DOWNLOAD = Regex("https://github\\.com/cyber-cyper/qvoice/releases/download/voices-[1-9][0-9]{0,3}/")
    private val INDIC = setOf("text_encoder", "config")
    private val CONFIG = setOf("config")
    private val VOWELS = setOf("vowels")
    private val withoutEspeak = setOf(VoiceFamily.SUPERTONIC, VoiceFamily.INDIC_TINY, VoiceFamily.EVERYVOICE, VoiceFamily.PIPER_RULES)
    private val ID = Regex("[A-Za-z0-9][A-Za-z0-9_.-]{0,119}")
    private val TAG = Regex("[A-Za-z]{2,3}(?:-[A-Za-z]{4})?(?:-(?:[A-Za-z]{2}|[0-9]{3}))?")
    private val SHA = Regex("[0-9a-f]{64}")
    private val PATH = Regex("[A-Za-z0-9_][A-Za-z0-9_.-]{0,127}")
    private val SUPER = setOf("duration_predictor", "text_encoder", "vector_estimator", "vocoder", "tts_json", "unicode_indexer", "voice_style")
    private val reserved = (BundledVoices.DEFAULT.map { it.manifest.id } + BundledVoices.RETIRED_IDS)
        .map { it.lowercase(Locale.ROOT) }.toSet()

    fun parseUntrusted(bytes: ByteArray): UnauthenticatedCatalogue {
        val root = obj(StrictCatalogueJson.parse(bytes), "catalogue")
        root.fields(setOf("schema", "version", "voices"))
        if (root.int("schema", 1, 1) != 1) invalid("catalogue schema")
        val version = root.int("version", 1, Int.MAX_VALUE)
        val entries = root.list("voices", 1, 256).map { entry(obj(it, "entry")) }
        if (entries.map { it.id.lowercase(Locale.ROOT) }.toSet().size != entries.size) invalid("duplicate pack ID")
        return UnauthenticatedCatalogue(Catalog(version, entries))
    }

    private fun entry(o: Obj): CatalogEntry {
        o.fields(setOf("manifest", "download", "installedSize", "summary"), setOf("acceptance", "speedHint"))
        val m = manifest(o.obj("manifest"))
        val d = o.obj("download")
        d.fields(setOf("url", "sha256", "size", "format", "root"))
        val url = d.str("url", 512)
        val base = url.removeSuffix("${m.id}.tar.bz2")
        if (base == url || !OWN_DOWNLOAD.matches(base)) invalid("download origin/path")
        val hash = d.str("sha256", 64)
        if (!SHA.matches(hash) || hash.all { it == '0' }) invalid("download digest")
        val size = d.long("size", 1, 2L * 1024 * 1024 * 1024)
        if (d.str("format") != ArchiveFormat.TAR_BZ2.key || d.str("root") != m.id) invalid("archive format/root")
        val installed = o.long("installedSize", 1, 4L * 1024 * 1024 * 1024)
        val acceptance = o.optionalString("acceptance")
        if (acceptance != if (m.license.name == "OpenRAIL-M") Licences.OPENRAIL_M else null) invalid("licence acceptance mismatch")
        val speed = o.optionalNumber("speedHint")?.let {
            val v = it.toDoubleOrNull() ?: invalid("speedHint")
            if (!v.isFinite() || v !in 0.01..20.0) invalid("speedHint")
            v.toFloat()
        }
        return CatalogEntry(m, DownloadInfo(url, hash, size, ArchiveFormat.TAR_BZ2, m.id), installed, o.str("summary", 512), acceptance, speed)
    }

    private fun manifest(o: Obj): VoiceManifest {
        o.fields(setOf("schema", "id", "family", "name", "version", "sampleRate", "languages", "quality", "files", "espeakData", "speakers", "defaultSpeaker", "license"), setOf("languageConfig"))
        val schema = o.int("schema", 1, 1)
        val id = identifier(o.str("id"))
        if (id.lowercase(Locale.ROOT) in reserved) invalid("reserved pack ID")
        val family = VoiceFamily.fromKey(o.str("family")) ?: invalid("family")
        if (family !in setOf(VoiceFamily.KOKORO, VoiceFamily.VITS, VoiceFamily.SUPERTONIC, VoiceFamily.INDIC_TINY, VoiceFamily.EVERYVOICE,
                VoiceFamily.PIPER_RULES)) invalid("unreviewed remote family")
        val langs = languages(o.list("languages", 1, 64))
        val speakers = o.list("speakers", 1, 256).map { speaker(obj(it, "speaker"), langs) }
        if (speakers.map { it.sid }.toSet().size != speakers.size || speakers.map { it.key.lowercase(Locale.ROOT) }.toSet().size != speakers.size) invalid("duplicate speaker")
        val default = o.str("defaultSpeaker")
        if (speakers.none { it.key == default }) invalid("default speaker")
        if (langs.any { l -> speakers.none { it.languages.isEmpty() || l in it.languages } }) invalid("language without speaker")
        val espeak = o.str("espeakData")
        val requiredEspeak = if (family in withoutEspeak) EspeakData.NONE else EspeakData.SHARED
        if (espeak != requiredEspeak.key) invalid("espeak policy")
        val files = files(o.obj("files"), family)
        val config = o.optionalObject("languageConfig")?.let { c ->
            c.values.mapValues { (tag, v) ->
                if (tag !in langs) invalid("language config tag")
                val x = obj(v, "language config")
                x.fields(setOf("espeakVoice"), setOf("lexicons", "dictDir", "ruleFsts"))
                LanguageConfig(x.str("espeakVoice", 32).also { if (!Regex("[a-z][a-z0-9-]{0,31}").matches(it)) invalid("espeak voice") }, x.optionalList("lexicons", 32)?.let(::paths),
                    x.optionalString("dictDir")?.let(::path), x.optionalList("ruleFsts", 32)?.let(::paths))
            }
        }.orEmpty()
        if (family == VoiceFamily.KOKORO) {
            if (config.keys != langs.toSet() || speakers.any { it.languages.size != 1 }) invalid("Kokoro language config/speaker coverage")
        } else if (config.isNotEmpty()) invalid("unsupported language config")
        val license = o.obj("license")
        license.fields(setOf("name", "holder", "url"))
        val name = license.str("name")
        if (Licences.textAssetFor(name) == null) invalid("unknown licence")
        val licenseUrl = license.str("url", 512)
        val uri = try { URI(licenseUrl) } catch (_: java.net.URISyntaxException) { invalid("licence URL") }
        if (uri.scheme != "https" || uri.host !in setOf("github.com", "huggingface.co") || uri.rawUserInfo != null || uri.port != -1 ||
            uri.rawQuery != null || uri.rawFragment != null || !uri.rawPath.matches(Regex("/[A-Za-z0-9_./-]+")) ||
            uri.rawPath.split('/').any { it == ".." || it == "." }) invalid("licence URL")
        return VoiceManifest(schema, id, family, o.str("name", 128), o.int("version", 1, Int.MAX_VALUE),
            o.int("sampleRate", 8000, 96000), langs, quality(o.str("quality")), files, requiredEspeak,
            speakers, default, LicenseInfo(name, license.str("holder", 256), licenseUrl), languageConfig = config)
    }

    private fun speaker(o: Obj, langs: List<String>): Speaker {
        o.fields(setOf("sid", "key", "name", "gender"), setOf("languages", "quality"))
        val tags = o.optionalList("languages", 64)?.let(::languages).orEmpty()
        if (tags.any { it !in langs }) invalid("speaker language")
        val gender = Gender.entries.firstOrNull { it.key == o.str("gender") } ?: invalid("gender")
        return Speaker(o.int("sid", 0, 4095), identifier(o.str("key")), o.str("name", 128), gender, tags,
            o.optionalString("quality")?.let(::quality))
    }

    private fun files(o: Obj, family: VoiceFamily): VoiceFiles {
        val common = setOf("model")
        val optional = setOf("lexicons", "dictDir", "ruleFsts")
        val required = when (family) {
            VoiceFamily.KOKORO -> common + setOf("tokens", "voices")
            VoiceFamily.VITS -> common + "tokens"
            VoiceFamily.SUPERTONIC, VoiceFamily.PIPER_RULES -> common + "extra"
            VoiceFamily.INDIC_TINY, VoiceFamily.EVERYVOICE -> common + setOf("vocoder", "extra")
            else -> invalid("family")
        }
        // Only a Piper voice for Arabic brings one: the model that adds its vowels (D-080).
        o.fields(required, when (family) {
            in withoutEspeak -> emptySet()
            VoiceFamily.VITS -> optional + "extra"
            else -> optional
        })
        val extra = o.optionalObject("extra")?.let { e ->
            e.fields(when (family) {
                VoiceFamily.INDIC_TINY -> INDIC
                VoiceFamily.EVERYVOICE, VoiceFamily.PIPER_RULES -> CONFIG
                VoiceFamily.VITS -> VOWELS
                else -> SUPER
            })
            e.values.mapValues { (k, _) -> path(e.str(k)) }
        }.orEmpty()
        val model = path(o.str("model"))
        if (!model.endsWith(".onnx") || (family == VoiceFamily.SUPERTONIC && model != extra["vector_estimator"])) invalid("model path")
        return VoiceFiles(model, if ("tokens" in required) path(o.str("tokens")) else null,
            if ("voices" in required) path(o.str("voices")) else null,
            o.optionalList("lexicons", 32)?.let(::paths).orEmpty(),
            vocoder = if ("vocoder" in required) path(o.str("vocoder")) else null,
            dictDir = o.optionalString("dictDir")?.let(::path),
            ruleFsts = o.optionalList("ruleFsts", 32)?.let(::paths).orEmpty(), extra = extra)
    }

    private fun quality(s: String): VoiceQuality = VoiceQuality.entries.firstOrNull { it.key == s } ?: invalid("quality")
    private fun identifier(s: String): String = s.also { if (!ID.matches(it) || it.endsWith('.')) invalid("identifier") }
    private fun path(s: String): String = s.also {
        if (it.length > 240 || it.split('/').any { p -> !PATH.matches(p) || p.endsWith('.') } ||
            it.substringAfterLast('/').equals(VoiceManifest.FILE_NAME, ignoreCase = true)) invalid("file path")
    }
    private fun paths(list: List<Any?>): List<String> = list.map { path(string(it, 240)) }.also {
        if (it.toSet().size != it.size) invalid("duplicate path")
    }
    private fun languages(list: List<Any?>): List<String> = list.map {
        string(it, 32).also { tag ->
            if (!TAG.matches(tag) || Locale.forLanguageTag(tag).toLanguageTag() != tag || tag == "und") invalid("language tag")
        }
    }.also { if (it.toSet().size != it.size) invalid("duplicate language") }

    private fun string(v: Any?, max: Int): String {
        val s = v as? String ?: invalid("expected string")
        if (s.isBlank() || s.length > max || s != s.trim() || s.any { it.isISOControl() || Character.getType(it) == Character.FORMAT.toInt() }) invalid("string bounds/control")
        return s
    }
    private fun obj(v: Any?, name: String): Obj {
        if (v !is Map<*, *>) invalid("expected $name object")
        @Suppress("UNCHECKED_CAST")
        return Obj(v as Map<String, Any?>)
    }
    private class Obj(val values: Map<String, Any?>) {
        fun fields(required: Set<String>, optional: Set<String> = emptySet()) {
            if (!values.keys.containsAll(required) || values.keys.any { it !in required && it !in optional }) invalid("missing or unknown field")
        }
        fun str(k: String, max: Int = 256) = string(values[k], max)
        fun optionalString(k: String): String? = if (values[k] == null) null else str(k)
        fun optionalNumber(k: String): String? = if (values[k] == null) null else (values[k] as? StrictCatalogueJson.NumberToken)?.text ?: invalid("expected number")
        fun long(k: String, lo: Long, hi: Long): Long {
            val n = optionalNumber(k)?.toLongOrNull() ?: invalid("expected integer: $k")
            if (n !in lo..hi) invalid("integer range: $k")
            return n
        }
        fun int(k: String, lo: Int, hi: Int) = long(k, lo.toLong(), hi.toLong()).toInt()
        fun obj(k: String) = obj(values[k], k)
        fun optionalObject(k: String): Obj? = if (k !in values) null else obj(k)
        fun list(k: String, lo: Int, hi: Int): List<Any?> {
            val a = values[k] as? List<*> ?: invalid("expected array: $k")
            if (a.size !in lo..hi) invalid("array bounds: $k")
            return a
        }
        fun optionalList(k: String, hi: Int): List<Any?>? = if (k !in values) null else list(k, 0, hi)
    }
}
