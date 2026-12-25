package com.riniso.qvoice.service

/**
 * What Android's TTS settings "Play" button and QVoice's own preview read
 * aloud. Kept short and simple so it sounds right in every voice; the app name
 * is transliterated in non-Latin scripts because a Tamil or Hindi voice would
 * otherwise spell out the Latin letters.
 */
object SampleTexts {
    private val samples = mapOf(
        "en" to "Hello! This is QVoice, a natural-sounding voice that works offline.",
        "hi" to "नमस्ते, यह क्यूवॉइस की आवाज़ है।",
        "ta" to "வணக்கம், இது க்யூவாய்ஸ் குரல்.",
        "ml" to "നമസ്കാരം, ഇത് ക്യൂവോയ്സ് ശബ്ദമാണ്.",
        // Native-script samples for future installed Indic voices. These do not
        // advertise a language or install a model by themselves.
        "te" to "నమస్కారం! మిమ్మల్ని కలవడం చాలా సంతోషంగా ఉంది.",
        "kn" to "ನಮಸ್ಕಾರ! ನಿಮ್ಮನ್ನು ಭೇಟಿಯಾಗಲು ಸಂತೋಷವಾಗಿದೆ.",
        "bn" to "নমস্কার! আপনার সঙ্গে পরিচিত হয়ে ভালো লাগল।",
        "mr" to "नमस्कार! तुम्हाला भेटून आनंद झाला.",
        "gu" to "નમસ્તે! તમને મળીને આનંદ થયો.",
        "pa" to "ਸਤ ਸ੍ਰੀ ਅਕਾਲ! ਤੁਹਾਨੂੰ ਮਿਲ ਕੇ ਖੁਸ਼ੀ ਹੋਈ।",
        "or" to "ନମସ୍କାର! ଆପଣଙ୍କୁ ଭେଟି ଖୁସି ଲାଗିଲା।",
        "as" to "নমস্কাৰ! আপোনাক লগ পাই ভাল লাগিল।",
        "ur" to "السلام علیکم! آپ سے مل کر خوشی ہوئی۔",
        "es" to "Hola, esta es la voz de QVoice.",
        "fr" to "Bonjour, voici la voix de QVoice.",
        "de" to "Hallo, das ist die Stimme von QVoice.",
        "it" to "Ciao, questa è la voce di QVoice.",
        "pt" to "Olá, esta é a voz do QVoice.",
        // Voice-library languages (Kokoro, Supertonic): a plain greeting,
        // without the app name, which these voices would spell letter by letter.
        "ar" to "أهلاً وسهلاً، كيف يمكنني مساعدتك؟",
        "bg" to "Здравейте! Приятно ми е да се запознаем.",
        "ca" to "Hola, és un plaer conèixer-te.",
        "cs" to "Dobrý den, těší mě.",
        "da" to "Hej, rart at møde dig.",
        "el" to "Γεια σας, χάρηκα για τη γνωριμία.",
        "et" to "Tere, meeldiv tutvuda.",
        "kk" to "Сәлеметсіз бе! Сізбен танысқаныма қуаныштымын.",
        "fi" to "Hei, hauska tavata.",
        "hr" to "Dobar dan, drago mi je.",
        "hu" to "Jó napot, örülök, hogy megismerhetem.",
        "is" to "Halló! Gaman að kynnast þér.",
        "id" to "Halo, senang bertemu dengan Anda.",
        "ja" to "こんにちは、はじめまして。",
        "ko" to "안녕하세요, 만나서 반갑습니다.",
        "lt" to "Labas, malonu susipažinti.",
        "lv" to "Sveiki, prieks iepazīties.",
        "nl" to "Hallo, leuk je te ontmoeten.",
        "pl" to "Dzień dobry, miło mi.",
        "ro" to "Bună ziua, mă bucur să vă cunosc.",
        "ru" to "Здравствуйте! Приятно познакомиться.",
        "sk" to "Dobrý deň, teší ma.",
        "sl" to "Dober dan, me veseli.",
        "sv" to "Hej, trevligt att träffas.",
        "tr" to "Merhaba, tanıştığımıza memnun oldum.",
        "uk" to "Добрий день! Приємно познайомитися.",
        "vi" to "Xin chào, rất vui được gặp bạn.",
        "zh" to "你好，很高兴认识你。",
        // Basic voices (eSpeak NG, D-070, slice 48): a plain greeting in each
        // of the languages only they speak; the rest fall back to English.
        "af" to "Hallo, aangename kennis.",
        "am" to "ሰላም! እንኳን ደህና መጡ።",
        "az" to "Salam, tanış olmağımıza şadam.",
        "be" to "Добры дзень! Рады пазнаёміцца.",
        "bs" to "Zdravo, drago mi je.",
        "cy" to "Helo, braf cwrdd â chi.",
        "eo" to "Saluton, estas plezuro renkonti vin.",
        "eu" to "Kaixo, pozten naiz zu ezagutzeaz.",
        "fa" to "سلام! از آشنایی با شما خوشحالم.",
        "ga" to "Dia duit, tá áthas orm bualadh leat.",
        "gd" to "Halò! Tha mi toilichte coinneachadh riut.",
        "gn" to "Mba'éichapa!",
        "haw" to "Aloha!",
        "he" to "שלום, נעים מאוד.",
        "ht" to "Bonjou! Mwen kontan rankontre w.",
        "hy" to "Բարև ձեզ, ուրախ եմ ծանոթանալ։",
        "ia" to "Bon die!",
        "ka" to "გამარჯობა, სასიამოვნოა თქვენი გაცნობა.",
        "kok" to "नमस्कार!",
        "ku" to "Silav! Ez kêfxweş im ku te nas dikim.",
        "ky" to "Саламатсызбы! Таанышканыма кубанычтамын.",
        "la" to "Salve! Gaudeo te cognoscere.",
        "lb" to "Moien! Freet mech, Iech kennenzeléieren.",
        "mi" to "Kia ora!",
        "mk" to "Здраво, мило ми е.",
        "ms" to "Selamat pagi! Gembira berjumpa dengan anda.",
        "mt" to "Bonġu, għandi pjaċir.",
        "my" to "မင်္ဂလာပါ။ တွေ့ရတာ ဝမ်းသာပါတယ်။",
        "nb" to "Hei, hyggelig å møte deg.",
        "ne" to "नमस्ते! तपाईंलाई भेटेर खुसी लाग्यो।",
        "om" to "Akkam jirta!",
        "qu" to "Allillanchu!",
        "si" to "ආයුබෝවන්! ඔබට කොහොමද?",
        "sq" to "Përshëndetje, gëzohem që ju njoh.",
        "sr" to "Здраво, драго ми је.",
        "sw" to "Habari! Nimefurahi kukutana nawe.",
        "th" to "สวัสดีครับ ยินดีที่ได้รู้จัก",
        "tk" to "Salam! Tanyşanyma şat.",
        "tn" to "Dumela!",
        "tt" to "Исәнмесез! Танышуыма шатмын.",
        "ug" to "ياخشىمۇسىز!",
        "uz" to "Salom, tanishganimdan xursandman.",
        "yue" to "你好，好高興識到你。",
        // EveryVoice voices (D-074): "Hello, pleased to meet you", to be
        // confirmed by native speakers like the voices themselves.
        "ckb" to "سڵاو! خۆشحاڵم بە ناسینت.",
        "ee" to "Woezɔ! Edzi dzɔm be medo go wò.",
        "ha" to "Sannu! Ina farin cikin haɗuwa da kai.",
        "hil" to "Kamusta! Nalipay ako nga nakilala ka.",
        "hne" to "जोहार! आप ले मिलके बने लागिस।",
        "ki" to "Wĩ mwega! Nĩndakena gũkuona.",
        "lg" to "Gyebale! Nsanyuse okukulaba.",
        "ln" to "Mbote! Nasepeli mingi ya kokutana na yo.",
        "luo" to "Amosi! Amor neni.",
        "nd" to "Salibonani! Ngiyathokoza ukukubona.",
        "ny" to "Moni! Ndasangalala kukumana nanu.",
        "sn" to "Mhoro! Ndafara kukuona.",
        "yo" to "Ẹ n lẹ́! Inú mi dùn láti pàdé yín.",
    )

    /** Languages with their own sample (the rest get English). */
    val languages: Set<String> get() = samples.keys

    fun forLanguage(language: String?): String =
        samples[TtsLocales.toIso2Language(language)] ?: samples.getValue("en")
}
