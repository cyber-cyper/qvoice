package android.content
import android.content.pm.PackageManager
import android.net.Uri
open class ActivityNotFoundException: RuntimeException()
open class Context { val applicationContext get() = this; val packageManager = PackageManager(); fun startActivity(intent: Intent) {} }
class Intent { constructor(action:String, uri:Uri?=null); constructor(other:Intent); fun addFlags(flags:Int)=this; fun setPackage(p:String)=this; fun putExtra(k:String,v:String)=this; companion object { const val ACTION_VIEW="view"; const val FLAG_ACTIVITY_NEW_TASK=1 } }
