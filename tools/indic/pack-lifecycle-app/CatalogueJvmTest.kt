/* GPL-3.0-or-later. Standalone JVM checks for the compiled-in metadata. */
package com.riniso.qvoice.integrationcheck
fun main() {
    val c=PrivatePackCatalogue
    c.selfCheck()
    check(c.pins().keys == setOf("text_encoder.onnx","flow_decoder.onnx","vocoder.onnx"))
    check(c.pins().values.sumOf { it.size } == 91006423L)
    check(c.resolve(c.packId,1,"ta-IN","ta-in-research-female").speaker == 0)
    check(c.resolve(c.packId,1,"ta-IN","ta-in-research-male").speaker == 1)
    check(c.pins() !== c.pins())
    println("PRIVATE_CATALOGUE_JVM_PASSED")
}
