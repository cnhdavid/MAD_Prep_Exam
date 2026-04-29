/*
 *
 *  * Copyright 2025 Google LLC. All rights reserved.
 *  *
 *  * Licensed under the Apache License, Version 2.0 (the "License");
 *  * you may not use this file except in compliance with the License.
 *  * You may obtain a copy of the License at
 *  *
 *  *     http://www.apache.org/licenses/LICENSE-2.0
 *  *
 *  * Unless required by applicable law or agreed to in writing, software
 *  * distributed under the License is distributed on an "AS IS" BASIS,
 *  * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  * See the License for the specific language governing permissions and
 *  * limitations under the License.
 *
 */

package com.example.notez.core.data

import android.content.Context
import androidx.ink.strokes.Stroke
import com.example.notez.core.ui.Converters
import com.example.notez.features.drawing.CustomBrushes
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Locale

class OfflineNotesRepository(
    private val notesDao: NoteDao,
    private val context: Context
) : NotesRepository {

    private val converters = Converters()

    override fun getAllNotesStream(): Flow<List<Note>> = notesDao.getAllNotes()

    override fun getNoteStream(id: Long): Flow<Note?> = notesDao.getNote(id)

    override suspend fun addNote(note: Note): Long {
        val currentTimestamp = getCurrentTimestamp()
        val noteWithTimestamps = note.copy(
            createdAt = currentTimestamp,
            lastModifiedAt = currentTimestamp
        )
        return notesDao.addNote(noteWithTimestamps)
    }

    override suspend fun updateNote(note: Note) {
        val updatedNote = note.copy(lastModifiedAt = getCurrentTimestamp())
        notesDao.updateNote(updatedNote)
    }

    private fun getCurrentTimestamp(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        return formatter.format(System.currentTimeMillis())
    }

    override suspend fun deleteNote(note: Note) = notesDao.deleteNote(note)

    override suspend fun updateNoteStrokes(
        noteId: Long,
        strokes: List<Stroke>,
        clientBrushFamilyId: String?
    ) {
        val customBrushes = CustomBrushes.getBrushes(context)
        val strokesData = strokes.map { converters.serializeStroke(it, customBrushes) }
        val strokesJson = Json.encodeToString(strokesData)

        val note = notesDao.getNoteById(noteId)
        if (note != null) {
            val updatedNote =
                note.copy(
                    strokesData = strokesJson,
                    clientBrushFamilyId = clientBrushFamilyId,
                    lastModifiedAt = getCurrentTimestamp()
                )
            notesDao.updateNote(updatedNote)
        }
    }

    override suspend fun getNoteStrokes(noteId: Long): List<Stroke> {
        val note = notesDao.getNoteById(noteId)
        val strokesJson = note?.strokesData ?: return emptyList()
        val customBrushes = CustomBrushes.getBrushes(context)

        val strokesData = Json.decodeFromString<List<String>>(strokesJson)
        return strokesData.mapNotNull { converters.deserializeStrokeFromString(it, customBrushes) }
    }

    override suspend fun toggleFavorite(noteId: Long) {
        val note = notesDao.getNoteById(noteId)
        if (note != null) {
            val updatedNote = note.copy(isFavorite = !note.isFavorite)
            updateNote(updatedNote)
        }
    }

    override suspend fun updateNoteImageUriList(noteId: Long, imageUriList: List<String>?) {
        val note = notesDao.getNoteById(noteId)
        if (note != null) {
            val updatedNote = note.copy(imageUriList = imageUriList)
            updateNote(updatedNote)
        }
    }

}