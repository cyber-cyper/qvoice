package android.content
interface SharedPreferences {
 fun getLong(key:String, fallback:Long):Long
 fun getString(key:String, fallback:String?):String?
 val all:Map<String, *>
 fun edit():Editor
 interface Editor { fun remove(key:String):Editor; fun putLong(key:String,value:Long):Editor; fun putString(key:String,value:String):Editor; fun apply() }
}
abstract class Context { val applicationContext:Context get()=this; abstract fun getSharedPreferences(name:String,mode:Int):SharedPreferences; companion object {const val MODE_PRIVATE=0} }
