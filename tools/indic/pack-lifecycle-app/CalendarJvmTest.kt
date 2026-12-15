package com.riniso.qvoice.research.indic
import java.time.LocalDate
import java.util.Locale
object CalendarJvmTest {
    @JvmStatic fun main(args:Array<String>) {
        val f=TamilCalendarFixture
        check(TamilNumberFrontend.normalize(f.TEXT)==f.EXPECTED) { TamilNumberFrontend.normalize(f.TEXT) }
        val plan=TamilDocumentPlan.plan(f.TEXT)
        check(plan.normalized==f.EXPECTED && plan.segments.size==2 && plan.segments.joinToString(" ")==f.EXPECTED)
        for(t in f.rejected){
            check(runCatching{TamilNumberFrontend.normalize(t)}.isFailure){"Short accepted $t"}
            check(runCatching{TamilDocumentPlan.plan(t)}.isFailure){"Document accepted $t"}
        }
        println("PASS exact corpus, two segments, ${f.rejected.size} rejected cases in both paths")
        var good=0;var bad=0
        val names="ஜனவரி பிப்ரவரி மார்ச் ஏப்ரல் மே ஜூன் ஜூலை ஆகஸ்ட் செப்டம்பர் அக்டோபர் நவம்பர் டிசம்பர்".split(' ')
        for(y in 1900..2099) for(m in 1..12) for(d in 1..31){
            val raw=String.format(Locale.ROOT,"%04d-%02d-%02d",y,m,d)
            val real=runCatching{LocalDate.of(y,m,d)}.isSuccess
            val expanded=runCatching{TamilNumberFrontend.normalize(raw)}
            check(expanded.isSuccess==real){raw}
            if(real){
                check(expanded.getOrThrow()=="${TamilNumberFrontend.cardinal(d)} ${names[m-1]} ${TamilNumberFrontend.cardinal(y)}")
                good++
            }else bad++
        }
        check(good==73049 && bad==1351)
        println("PASS $good valid Gregorian dates and $bad invalid dates against java.time.LocalDate")
        for(h in 0..23) for(m in 0..59){
            val raw=String.format(Locale.ROOT,"நேரம் %02d:%02d",h,m)
            check(TamilNumberFrontend.normalize(raw)=="நேரம் ${TamilNumberFrontend.cardinal(h)} மணி ${TamilNumberFrontend.cardinal(m)} நிமிடம்")
        }
        println("PASS all 1440 clock minute values, including midnight and 23:59")
        check(TamilNumberFrontend.normalize("2024-02-29!").endsWith("!"))
        check(TamilNumberFrontend.normalize("நேரம் 23:59?").endsWith("?"))
        check(TamilDocumentPlan.plan("தேதி 2026-12-14.\nநேரம் 09:05. பின்னர் நேரம் 18:30.").normalized==f.EXPECTED)
        println("PASS punctuation and document newline handling")
    }
}
