    package com.sakhovat.pharmacy.data

    import androidx.room.Dao
    import androidx.room.Insert
    import androidx.room.OnConflictStrategy
    import androidx.room.Query
    import kotlinx.coroutines.flow.Flow

    @Dao
    interface MedicineDao {
        @Query("SELECT * FROM medicines ORDER BY nameRu")
        fun getAll(): Flow<List<Medicine>>

        @Query("SELECT * FROM medicines WHERE isPopular = 1 ORDER BY nameRu")
        fun getPopular(): Flow<List<Medicine>>

        @Query("SELECT * FROM medicines WHERE nameRu LIKE '%' || :query || '%' OR nameTj LIKE '%' || :query || '%' ORDER BY nameRu")
        fun search(query: String): Flow<List<Medicine>>

        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insert(medicine: Medicine): Long

        @androidx.room.Update
        suspend fun update(medicine: Medicine)

        @androidx.room.Delete
        suspend fun delete(medicine: Medicine)

        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertAll(items: List<Medicine>)

        @Query("SELECT COUNT(*) FROM medicines")
        suspend fun count(): Int

        @Query("SELECT * FROM medicines WHERE nameRu = :name LIMIT 1")
        suspend fun getByName(name: String): Medicine?

        @Query("UPDATE medicines SET imageName = :imageName WHERE nameRu = :name")
        suspend fun updateImageName(name: String, imageName: String)
    }
