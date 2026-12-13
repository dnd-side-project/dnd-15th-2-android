package com.qello.data.mapper

import com.mikepenz.aboutlibraries.entity.Library
import com.qello.domain.model.OpenSourceLibrary

internal fun Library.toDomain(): OpenSourceLibrary = OpenSourceLibrary(
    id = uniqueId,
    name = name,
    licenseName = licenses.joinToString { it.name }.ifBlank { null },
    url = licenses.firstNotNullOfOrNull { license -> license.url?.ifBlank { null } } ?: website?.ifBlank { null },
)
