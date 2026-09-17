package me.steven.indrev.datagen

import net.minecraft.resources.Identifier
import java.io.File

interface DataFactory<T, P> {

    val extension: String

    fun getFileName(t: T, id: Identifier): String = id.path

    fun generate(): P?

    fun write(file: File, t: P)
}