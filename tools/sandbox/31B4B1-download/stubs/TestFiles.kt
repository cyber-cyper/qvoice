package com.riniso.qvoice
object TestFiles {
 fun tempDir(prefix:String)=java.nio.file.Files.createTempDirectory(prefix).toFile()
 fun sha256(bytes:ByteArray)=java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it)}
 fun file(name:String,data:String)=name.toByteArray()+data.toByteArray()
 fun file(name:String,size:Int)=name.toByteArray()+ByteArray(size)
 fun tarBz2(vararg items:ByteArray)=items.fold(byteArrayOf()){a,b->a+b}
}
