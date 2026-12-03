package com.veto.pathoaviaires.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [SigneAppel::class, Variant::class, SigneVariantCrossRef::class, MediaAttachment::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pathoDao(): PathoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "patho_aviaires_db"
                )
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    val dao = database.pathoDao()
                    // Exemples de départ modifiables/supprimables
                    val sResp = dao.insertSigne(
                        SigneAppel(
                            nom = "Râles trachéaux et jetage",
                            categorie = "Respiratoire",
                            description = "Bruits respiratoires audibles, dyspnée, secouement de tête."
                        )
                    )
                    val sPonte = dao.insertSigne(
                        SigneAppel(
                            nom = "Chute de ponte & œufs déformés",
                            categorie = "Ponte",
                            description = "Baisse brutale de production, coquilles molles, striées ou dépigmentées."
                        )
                    )
                    val sDiarrhee = dao.insertSigne(
                        SigneAppel(
                            nom = "Diarrhée crayeuse / urates abondants",
                            categorie = "Digestif / Rénal",
                            description = "Fientes blanchâtres liquides, déshydratation."
                        )
                    )

                    val vBI = dao.insertVariant(
                        Variant(
                            titre = "Bronchite Infectieuse (IB) - Forme respiratoire & ponte",
                            etiologieProbable = "Coronavirus aviaire (IBV)",
                            ageCible = "Tous âges (critique en ponte)",
                            lesionsNecropsie = "Trachéite catarrhale, bouchons caséeux à la bifurcation trachéale, atrophie oviducte.",
                            recommandations = "1. Vérifier la température du bâtiment et la ventilation (ammoniac).
2. Prélever écouvillons trachéaux pour PCR/sérologie.
3. Renforcer biosécurité.",
                            traitements = "Pas de traitement antiviral spécifique. Soutien : mucolytiques (bromhexine), vitamines A/D3/E, antibiothérapie de couverture uniquement si surinfection E. coli.",
                            sourceReference = "Exemple initial - À enrichir selon vos livres et cas terrain"
                        )
                    )

                    val vBINephro = dao.insertVariant(
                        Variant(
                            titre = "Bronchite Infectieuse - Variant néphropathogène",
                            etiologieProbable = "Souche IBV néphropathogène (ex: QX)",
                            ageCible = "Poulet de chair / Poulette 2-6 semaines",
                            lesionsNecropsie = "Reins hypertrophiés, pâles, marbrés avec dépôts d'urates dans les uretères.",
                            recommandations = "Réduire temporairement le taux protéique de l'aliment, assurer un accès illimité à l'eau propre.",
                            traitements = "Hépato-protecteurs et diurétiques doux (sorbitol, extraits végétaux), électrolytes dans l'eau de boisson.",
                            sourceReference = "Exemple initial"
                        )
                    )

                    dao.insertCrossRef(SigneVariantCrossRef(sResp, vBI))
                    dao.insertCrossRef(SigneVariantCrossRef(sPonte, vBI))
                    dao.insertCrossRef(SigneVariantCrossRef(sResp, vBINephro))
                    dao.insertCrossRef(SigneVariantCrossRef(sDiarrhee, vBINephro))
                }
            }
        }
    }
}
