package com.veto.pathoaviaires.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.veto.pathoaviaires.data.*
import com.veto.pathoaviaires.util.StorageHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

class PathoViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getDatabase(application).pathoDao()

    val allSignesAvecVariants: StateFlow<List<SigneAvecVariants>> = dao.getAllSignesAvecVariants()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allVariantsAvecSignes: StateFlow<List<VariantAvecSignes>> = dao.getAllVariantsAvecSignes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMedia: StateFlow<List<MediaAttachment>> = dao.getAllMedia()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Sélection multi-signes pour le diagnostic différentiel
    private val _selectedSigneIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedSigneIds: StateFlow<Set<Long>> = _selectedSigneIds.asStateFlow()

    fun toggleSigneSelection(signeId: Long) {
        _selectedSigneIds.update { current ->
            if (current.contains(signeId)) current - signeId else current + signeId
        }
    }

    fun clearSigneSelection() {
        _selectedSigneIds.value = emptySet()
    }

    // Créer un Signe d'appel + photos
    fun saveSigne(
        id: Long = 0,
        nom: String,
        categorie: String,
        description: String,
        photoUris: List<Uri>
    ) {
        viewModelScope.launch {
            val savedId = if (id == 0L) {
                dao.insertSigne(SigneAppel(nom = nom.trim(), categorie = categorie.trim(), description = description.trim()))
            } else {
                dao.updateSigne(SigneAppel(id = id, nom = nom.trim(), categorie = categorie.trim(), description = description.trim()))
                id
            }
            photoUris.forEach { uri ->
                val path = StorageHelper.copyUriToInternalStorage(getApplication(), uri)
                if (path != null) {
                    dao.insertMedia(MediaAttachment(ownerType = "SIGNE", ownerId = savedId, filePath = path))
                }
            }
        }
    }

    // Créer ou approfondir un Variant et le relier à un ou plusieurs Signes d'appel
    fun saveVariant(
        id: Long = 0,
        titre: String,
        etiologieProbable: String,
        ageCible: String,
        lesionsNecropsie: String,
        recommandations: String,
        traitements: String,
        sourceReference: String,
        linkedSigneIds: Set<Long>,
        newPhotoUris: List<Uri>
    ) {
        viewModelScope.launch {
            val variantObj = Variant(
                id = id,
                titre = titre.trim(),
                etiologieProbable = etiologieProbable.trim(),
                ageCible = ageCible.trim(),
                lesionsNecropsie = lesionsNecropsie.trim(),
                recommandations = recommandations.trim(),
                traitements = traitements.trim(),
                sourceReference = sourceReference.trim(),
                dateMiseAJour = System.currentTimeMillis()
            )
            val savedId = if (id == 0L) {
                dao.insertVariant(variantObj)
            } else {
                dao.updateVariant(variantObj)
                id
            }

            dao.clearSignesForVariant(savedId)
            linkedSigneIds.forEach { sId ->
                dao.insertCrossRef(SigneVariantCrossRef(signeId = sId, variantId = savedId))
            }

            newPhotoUris.forEach { uri ->
                val path = StorageHelper.copyUriToInternalStorage(getApplication(), uri)
                if (path != null) {
                    dao.insertMedia(MediaAttachment(ownerType = "VARIANT", ownerId = savedId, filePath = path))
                }
            }
        }
    }

    fun deleteMedia(media: MediaAttachment) {
        viewModelScope.launch {
            try { File(media.filePath).delete() } catch (_: Exception) {}
            dao.deleteMedia(media)
        }
    }

    fun deleteVariant(variant: Variant) {
        viewModelScope.launch {
            dao.deleteVariant(variant)
        }
    }

    fun deleteSigne(signe: SigneAppel) {
        viewModelScope.launch {
            dao.deleteSigne(signe)
        }
    }

    suspend fun createBackupFile(): File {
        return StorageHelper.exportJsonBackup(getApplication(), dao)
    }
}
