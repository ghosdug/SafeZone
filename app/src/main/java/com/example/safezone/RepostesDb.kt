package com.example.safezone

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ReportesDB(context: Context) :
    SQLiteOpenHelper(context, "safezone.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE reportes (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "titulo TEXT NOT NULL, " +
                    "categoria TEXT NOT NULL, " +
                    "descripcion TEXT NOT NULL, " +
                    "ubicacion TEXT NOT NULL, " +
                    "foto_path TEXT, " +
                    "estado TEXT NOT NULL DEFAULT 'Pendiente')"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS reportes")
        onCreate(db)
    }

    // Guarda un reporte y devuelve el id que le asignó la base de datos
    fun insertar(r: Reporte): Long {
        val valores = ContentValues().apply {
            put("titulo", r.titulo)
            put("categoria", r.categoria)
            put("descripcion", r.descripcion)
            put("ubicacion", r.ubicacion)
            put("foto_path", r.fotoPath)
            put("estado", r.estado)
        }
        return writableDatabase.insert("reportes", null, valores)
    }

    // Trae todos los reportes, los más nuevos primero
    fun obtenerTodos(): List<Reporte> {
        val lista = mutableListOf<Reporte>()
        val cursor = readableDatabase.rawQuery(
            "SELECT id, titulo, categoria, descripcion, ubicacion, foto_path, estado " +
                    "FROM reportes ORDER BY id DESC",
            null
        )
        cursor.use {
            while (it.moveToNext()) {
                lista.add(
                    Reporte(
                        id = it.getLong(0),
                        titulo = it.getString(1),
                        categoria = it.getString(2),
                        descripcion = it.getString(3),
                        ubicacion = it.getString(4),
                        fotoPath = if (it.isNull(5)) null else it.getString(5),
                        estado = it.getString(6)
                    )
                )
            }
        }
        return lista
    }

    fun marcarResuelto(id: Long) {
        val valores = ContentValues().apply { put("estado", "Resuelto") }
        writableDatabase.update("reportes", valores, "id = ?", arrayOf(id.toString()))
    }

    fun eliminar(id: Long) {
        writableDatabase.delete("reportes", "id = ?", arrayOf(id.toString()))
    }
}