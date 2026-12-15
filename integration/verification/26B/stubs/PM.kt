package android.content.pm
import android.content.Intent
class PackageManager { class NameNotFoundException: Exception(); class ApplicationInfoFlags { companion object { fun of(v:Long)=ApplicationInfoFlags() } }; class Info(val enabled:Boolean=true); fun getApplicationInfo(p:String, flags:ApplicationInfoFlags)=Info(); fun getApplicationInfo(p:String, flags:Int)=Info(); fun getLaunchIntentForPackage(p:String):Intent?=Intent("launch") }
