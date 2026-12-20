package com.evrx.gatsu.util

import android.net.Uri

enum class DocumentKind(val label: String) {
    PDF("PDF"), EPUB("EPUB"), CBZ("CBZ"), CBR("CBR"),
    DOCX("DOCX"), XLSX("XLSX"), PPTX("PPTX"), DOC("DOC"),
    XLS("XLS"), PPT("PPT"), ODT("ODT"), ODS("ODS"), ODP("ODP"),
    TXT("TXT"), IMAGE("Imagen"), UNKNOWN("Archivo")
}

fun Uri.fileName(contextName: String?): String =
    contextName?.substringAfterLast('/')?.ifBlank { toString() } ?: lastPathSegment ?: "Documento"

fun detectKind(name: String?, mime: String?): DocumentKind {
    val value = "${name.orEmpty().lowercase()} ${mime.orEmpty().lowercase()}"
    return when {
        value.contains(".pdf") || value.contains("application/pdf") -> DocumentKind.PDF
        value.contains(".epub") || value.contains("epub+zip") -> DocumentKind.EPUB
        value.contains(".cbz") || value.contains("comicbook+zip") -> DocumentKind.CBZ
        value.contains(".cbr") || value.contains("comicbook-rar") -> DocumentKind.CBR
        value.contains(".docx") || value.contains("wordprocessingml") -> DocumentKind.DOCX
        value.contains(".xlsx") || value.contains("spreadsheetml") -> DocumentKind.XLSX
        value.contains(".pptx") || value.contains("presentationml") -> DocumentKind.PPTX
        value.contains(".ods") || value.contains("vnd.oasis.opendocument.spreadsheet") -> DocumentKind.ODS
        value.contains(".odt") || value.contains("vnd.oasis.opendocument.text") -> DocumentKind.ODT
        value.contains(".odp") || value.contains("vnd.oasis.opendocument.presentation") -> DocumentKind.ODP
        value.contains(".xls") || value.contains("ms-excel") -> DocumentKind.XLS
        value.contains(".ppt") || value.contains("ms-powerpoint") -> DocumentKind.PPT
        value.contains(".doc") || value.contains("msword") -> DocumentKind.DOC
        value.contains(".txt") || value.contains("text/plain") -> DocumentKind.TXT
        value.contains("image/") || Regex("""\.(jpg|jpeg|png|gif|webp|bmp|heic|heif|svg)$""").containsMatchIn(value) -> DocumentKind.IMAGE
        else -> DocumentKind.UNKNOWN
    }
}
