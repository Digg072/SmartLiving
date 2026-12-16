package com.example.smartlivingmobile.modelo;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.Map;
import android.database.Cursor;
import java.util.HashMap;

public class SmartLivingBDHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "smartliving.db";

    private static final int DB_VERSION = 1;

    private static final String TABLE_ITENS = "itens";

    private static final String TABLE_CATEGORIAS = "categorias";

    private static final String TABLE_DESPENSA = "despensa";

    private final SQLiteDatabase db;

    public SmartLivingBDHelper(Context context) {

        super(context, DB_NAME, null, DB_VERSION);

        db = getWritableDatabase();
    }

    private void adicionarItemBD(Item item) {

        ContentValues valores = new ContentValues();

        valores.put("id", item.getId());

        valores.put("nome", item.getNome());

        valores.put("quantidade", item.getQuantidade());

        valores.put("unidade", item.getUnidade());

        valores.put("categoria_id", item.getCategoriaId());

        valores.put("validade", item.getValidade());

        valores.put("despensa_id", item.getDespensaId());

        db.insertOrThrow(
                TABLE_ITENS,
                null,
                valores
        );
    }

    private void adicionarCategoriaBD(
            int id,
            String nome) {

        ContentValues valores = new ContentValues();

        valores.put("id", id);

        valores.put("nome", nome);

        db.insertOrThrow(
                TABLE_CATEGORIAS,
                null,
                valores
        );
    }

    public void guardarDespensaBD(
            int utilizadorId,
            String servidor,
            int despensaId,
            String nomeDespensa,
            ArrayList<Item> itens,
            Map<Integer, String> categorias) {

        db.beginTransaction();

        try {

            // Remover os dados anteriores.
            db.delete(TABLE_ITENS, null, null);

            db.delete(TABLE_CATEGORIAS, null, null);

            db.delete(TABLE_DESPENSA, null, null);

            // Guardar informação da despensa.
            ContentValues despensa = new ContentValues();

            despensa.put("id", 1);

            despensa.put("utilizador_id", utilizadorId);

            despensa.put("servidor", servidor);

            despensa.put("despensa_id", despensaId);

            despensa.put("nome", nomeDespensa);

            despensa.put(
                    "ultima_atualizacao",
                    System.currentTimeMillis()
            );

            db.insertOrThrow(
                    TABLE_DESPENSA,
                    null,
                    despensa
            );

            // Guardar categorias.
            for (Map.Entry<Integer, String> categoria
                    : categorias.entrySet()) {

                adicionarCategoriaBD(
                        categoria.getKey(),
                        categoria.getValue()
                );
            }

            // Guardar itens.
            for (Item item : itens) {

                adicionarItemBD(item);
            }

            db.setTransactionSuccessful();

        } finally {

            db.endTransaction();
        }
    }

    public void limparBD() {

        db.beginTransaction();

        try {

            db.delete(TABLE_ITENS, null, null);

            db.delete(TABLE_CATEGORIAS, null, null);

            db.delete(TABLE_DESPENSA, null, null);

            db.setTransactionSuccessful();

        } finally {

            db.endTransaction();
        }
    }

    public Cursor getDespensaBD(
            int utilizadorId,
            String servidor) {

        return db.query(
                TABLE_DESPENSA,
                null,
                "utilizador_id = ? AND servidor = ?",
                new String[]{
                        String.valueOf(utilizadorId),
                        servidor
                },
                null,
                null,
                null
        );
    }

    public ArrayList<Item> getAllItensBD(int despensaId) {

        ArrayList<Item> itens = new ArrayList<>();

        try (Cursor cursor = db.query(
                TABLE_ITENS,
                null,
                "despensa_id = ?",
                new String[]{String.valueOf(despensaId)},
                null,
                null,
                "nome ASC"
        )) {

            while (cursor.moveToNext()) {

                Item item = new Item();

                item.setId(cursor.getInt(
                        cursor.getColumnIndexOrThrow("id")
                ));

                item.setNome(cursor.getString(
                        cursor.getColumnIndexOrThrow("nome")
                ));

                item.setQuantidade(cursor.getDouble(
                        cursor.getColumnIndexOrThrow("quantidade")
                ));

                item.setUnidade(cursor.getString(
                        cursor.getColumnIndexOrThrow("unidade")
                ));

                item.setCategoriaId(cursor.getInt(
                        cursor.getColumnIndexOrThrow("categoria_id")
                ));

                item.setValidade(cursor.getString(
                        cursor.getColumnIndexOrThrow("validade")
                ));

                item.setDespensaId(cursor.getInt(
                        cursor.getColumnIndexOrThrow("despensa_id")
                ));

                itens.add(item);
            }
        }

        return itens;
    }

    public Map<Integer, String> getCategoriasBD() {

        Map<Integer, String> categorias = new HashMap<>();

        try (Cursor cursor = db.query(
                TABLE_CATEGORIAS,
                null,
                null,
                null,
                null,
                null,
                "nome ASC"
        )) {

            while (cursor.moveToNext()) {

                int id = cursor.getInt(
                        cursor.getColumnIndexOrThrow("id")
                );

                String nome = cursor.getString(
                        cursor.getColumnIndexOrThrow("nome")
                );

                categorias.put(id, nome);
            }
        }

        return categorias;
    }


    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL(
                "CREATE TABLE " + TABLE_DESPENSA + " (" +
                        "id INTEGER PRIMARY KEY, " +
                        "utilizador_id INTEGER NOT NULL, " +
                        "servidor TEXT NOT NULL, " +
                        "despensa_id INTEGER NOT NULL, " +
                        "nome TEXT NOT NULL, " +
                        "ultima_atualizacao INTEGER NOT NULL)"
        );

        db.execSQL(
                "CREATE TABLE " + TABLE_CATEGORIAS + " (" +
                        "id INTEGER PRIMARY KEY, " +
                        "nome TEXT NOT NULL)"
        );

        db.execSQL(
                "CREATE TABLE " + TABLE_ITENS + " (" +
                        "id INTEGER PRIMARY KEY, " +
                        "nome TEXT NOT NULL, " +
                        "quantidade REAL NOT NULL, " +
                        "unidade TEXT NOT NULL, " +
                        "categoria_id INTEGER NOT NULL, " +
                        "validade TEXT, " +
                        "despensa_id INTEGER NOT NULL)"
        );
    }

    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion) {

        db.execSQL(
                "DROP TABLE IF EXISTS " + TABLE_ITENS
        );

        db.execSQL(
                "DROP TABLE IF EXISTS " + TABLE_CATEGORIAS
        );

        db.execSQL(
                "DROP TABLE IF EXISTS " + TABLE_DESPENSA
        );

        onCreate(db);
    }
}