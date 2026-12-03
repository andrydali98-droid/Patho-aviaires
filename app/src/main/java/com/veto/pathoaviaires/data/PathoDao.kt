package com.veto.pathoaviaires.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PathoDao {
    // Signes d'appel
    @Query("SELECT * FROM signes_appel ORDER BY nom ASC")
    fun getAllSignes(): Flow<List<SigneAppel>>

    @Transaction
    @Query("SELECT * FROM signes_appel ORDER BY nom ASC")
    fun getAllSignesAvecVariants(): Flow<List<SigneAvecVariants>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSigne(signe: SigneAppel): Long

    @Update
    suspend fun updateSigne(signe: SigneAppel)

    @Delete
    suspend fun deleteSigne(signe: SigneAppel)

    // Variants
    @Query("SELECT * FROM variants ORDER BY dateMiseAJour DESC")
    fun getAllVariants(): Flow<List<Variant>>

    @Transaction
    @Query("SELECT * FROM variants ORDER BY dateMiseAJour DESC")
    fun getAllVariantsAvecSignes(): Flow<List<VariantAvecSignes>>

    @Transaction
    @Query("SELECT * FROM variants WHERE id = :variantId")
    fun getVariantAvecSignes(variantId: Long): Flow<VariantAvecSignes?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVariant(variant: Variant): Long

    @Update
    suspend fun updateVariant(variant: Variant)

    @Delete
    suspend fun deleteVariant(variant: Variant)

    // Relations N:M
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRef(crossRef: SigneVariantCrossRef)

    @Query("DELETE FROM signe_variant_cross_ref WHERE variantId = :variantId")
    suspend fun clearSignesForVariant(variantId: Long)

    @Query("DELETE FROM signe_variant_cross_ref WHERE signeId = :signeId AND variantId = :variantId")
    suspend fun deleteCrossRef(signeId: Long, variantId: Long)

    // Photos / Médias
    @Query("SELECT * FROM media_attachments WHERE ownerType = :type AND ownerId = :ownerId ORDER BY dateAjout DESC")
    fun getMediaForOwner(type: String, ownerId: Long): Flow<List<MediaAttachment>>

    @Query("SELECT * FROM media_attachments")
    fun getAllMedia(): Flow<List<MediaAttachment>>

    @Insert
    suspend fun insertMedia(media: MediaAttachment): Long

    @Delete
    suspend fun deleteMedia(media: MediaAttachment)

    // Export / Import complet
    @Query("SELECT * FROM signes_appel")
    suspend fun getAllSignesOnce(): List<SigneAppel>

    @Query("SELECT * FROM variants")
    suspend fun getAllVariantsOnce(): List<Variant>

    @Query("SELECT * FROM signe_variant_cross_ref")
    suspend fun getAllCrossRefsOnce(): List<SigneVariantCrossRef>
}
