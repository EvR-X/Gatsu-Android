package com.evrx.gatsu.reader.rar

object RarNative {
    init {
        System.loadLibrary("gatsu_rar")
    }

    external fun extract(archivePath: String, outputDirectory: String): Int
}
