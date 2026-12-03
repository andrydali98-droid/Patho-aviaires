package com.veto.pathoaviaires.data

import androidx.room.*

@Entity(tableName = "signes_appel")
data class SigneAppel(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nom: String,
    val categorie: String = "Général", // Respiratoire, Digestif, Nerveux, Ponte, Locomoteur, Mortalité...
    val description: String = "",
    val dateCreation: Long = System.currentTimeMillis()
)

@Entity(tableName = "variants")
data class Variant(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titre: String, // Ex: "Bronchite Infectieuse - Forme néphropathogène" ou "Variant 1 : Trachéite hémorragique"
    val etiologieProbable: String = "",
    val ageCible: String = "", // Ex: "14 - 28 jours"
    val lesionsNecropsie: String = "",
    val recommandations: String = "", // Biosécurité, prélèvements, conduite d'élevage
    val traitements: String = "", // Molécules, posologie, vaccination d'urgence, soutien
    val sourceReference: String = "", // Livre, page, ou cas terrain (ex: "Manuel Aviaire p.142 / Cas Ferme Ivato")
    val dateMiseAJour: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "signe_variant_cross_ref",
    primaryKeys = ["signeId", "variantId"],
    indices = [Index("variantId"), Index("signeId")]
)
data class SigneVariantCrossRef(
    val signeId: Long,
    val variantId: Long
)

@Entity(tableName = "media_attachments")
data class MediaAttachment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerType: String, // "SIGNE" ou "VARIANT"
    val ownerId: Long,
    val filePath: String,
    val legende: String = "",
    val dateAjout: Long = System.currentTimeMillis()
)

data class SigneAvecVariants(
    @Embedded val signe: SigneAppel,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = SigneVariantCrossRef::class,
            parentColumn = "signeId",
            entityColumn = "variantId"
        )
    )
    val variants: List<Variant>
)

data class VariantAvecSignes(
    @Embedded val variant: Variant,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = SigneVariantCrossRef::class,
            parentColumn = "variantId",
            entityColumn = "signeId"
        )
    )
    val signes: List<SigneAppel>
)
