package android.app
class DownloadManager { companion object {
 const val STATUS_PENDING=1; const val STATUS_RUNNING=2; const val STATUS_PAUSED=4; const val STATUS_SUCCESSFUL=8
 const val PAUSED_QUEUED_FOR_WIFI=3; const val PAUSED_WAITING_FOR_NETWORK=2
 const val ERROR_INSUFFICIENT_SPACE=1006; const val ERROR_DEVICE_NOT_FOUND=1007; const val ERROR_FILE_ERROR=1001
} }
