package com.veto.pathoaviaires.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.veto.pathoaviaires.data.*
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainAppScreen(viewModel: PathoViewModel) {
    var currentTab by remember { mutableIntStateOf(0) }
    var editingSigneItem by remember { mutableStateOf<SigneAvecVariants?>(null) }
    var showSigneDialog by remember { mutableStateOf(false) }
    var editingVariantId by remember { mutableStateOf<Long?>(null) }
    var showVariantEditor by remember { mutableStateOf(false) }
    var preselectedSigneForNewVariant by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var viewingVariantId by remember { mutableStateOf<Long?>(null) }

    val signesAvecVariants by viewModel.allSignesAvecVariants.collectAsState()
    val variantsAvecSignes by viewModel.allVariantsAvecSignes.collectAsState()
    val allMedia by viewModel.allMedia.collectAsState()
    val selectedSigneIds by viewModel.selectedSigneIds.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (viewingVariantId != null) {
        val item = variantsAvecSignes.find { it.variant.id == viewingVariantId }
        if (item != null) {
            VariantDetailScreen(
                item = item,
                mediaList = allMedia.filter { it.ownerType == "VARIANT" && it.ownerId == item.variant.id },
                onBack = { viewingVariantId = null },
                onEdit = {
                    editingVariantId = item.variant.id
                    showVariantEditor = true
                },
                onDelete = {
                    viewModel.deleteVariant(item.variant)
                    viewingVariantId = null
                }
            )
            return
        }
    }

    if (showVariantEditor) {
        val existing = variantsAvecSignes.find { it.variant.id == editingVariantId }
        VariantEditorScreen(
            existing = existing,
            existingMedia = if (existing != null) allMedia.filter { it.ownerType == "VARIANT" && it.ownerId == existing.variant.id } else emptyList(),
            allSignes = signesAvecVariants.map { it.signe },
            initialLinkedSignes = existing?.signes?.map { it.id }?.toSet() ?: preselectedSigneForNewVariant,
            onDismiss = {
                showVariantEditor = false
                editingVariantId = null
            },
            onSave = { titre, etio, age, lesions, reco, trait, source, linkedIds, newPhotos ->
                viewModel.saveVariant(
                    id = existing?.variant?.id ?: 0L,
                    titre = titre,
                    etiologieProbable = etio,
                    ageCible = age,
                    lesionsNecropsie = lesions,
                    recommandations = reco,
                    traitements = trait,
                    sourceReference = source,
                    linkedSigneIds = linkedIds,
                    newPhotoUris = newPhotos
                )
                showVariantEditor = false
                editingVariantId = null
            },
            onDeleteMedia = { viewModel.deleteMedia(it) }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Patho aviaires", fontWeight = FontWeight.Bold)
                        Text(
                            "${signesAvecVariants.size} signes • ${variantsAvecSignes.size} variants",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            val file = viewModel.createBackupFile()
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Exporter sauvegarde JSON"))
                        }
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Sauvegarder / Exporter")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text("Diagnostic") }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Default.MedicalServices, contentDescription = null) },
                    label = { Text("Signes (${signesAvecVariants.size})") }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Default.AccountTree, contentDescription = null) },
                    label = { Text("Variants (${variantsAvecSignes.size})") }
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (currentTab == 1) {
                        editingSigneItem = null
                        showSigneDialog = true
                    } else {
                        editingVariantId = null
                        preselectedSigneForNewVariant = selectedSigneIds
                        showVariantEditor = true
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Ajouter", tint = Color.White)
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (currentTab) {
                0 -> DiagnosticMultiSignesTab(
                    signesAvecVariants = signesAvecVariants,
                    variantsAvecSignes = variantsAvecSignes,
                    selectedSigneIds = selectedSigneIds,
                    onToggleSigne = { viewModel.toggleSigneSelection(it) },
                    onClearSelection = { viewModel.clearSigneSelection() },
                    onOpenVariant = { viewingVariantId = it },
                    onCreateVariantFromSelection = {
                        editingVariantId = null
                        preselectedSigneForNewVariant = selectedSigneIds
                        showVariantEditor = true
                    }
                )
                1 -> SignesCatalogTab(
                    signesAvecVariants = signesAvecVariants,
                    allMedia = allMedia,
                    onAddSigne = {
                        editingSigneItem = null
                        showSigneDialog = true
                    },
                    onEditSigne = { item ->
                        editingSigneItem = item
                        showSigneDialog = true
                    },
                    onDeleteSigne = { viewModel.deleteSigne(it) },
                    onAddVariantForSigne = { sId ->
                        editingVariantId = null
                        preselectedSigneForNewVariant = setOf(sId)
                        showVariantEditor = true
                    },
                    onOpenVariant = { viewingVariantId = it }
                )
                2 -> VariantsLibraryTab(
                    variantsAvecSignes = variantsAvecSignes,
                    allMedia = allMedia,
                    onOpenVariant = { viewingVariantId = it },
                    onEditVariant = { vId ->
                        editingVariantId = vId
                        showVariantEditor = true
                    }
                )
            }
        }
    }

    if (showSigneDialog) {
        val currentSigne = editingSigneItem?.signe
        val existingSigneMedia = if (currentSigne != null) {
            allMedia.filter { it.ownerType == "SIGNE" && it.ownerId == currentSigne.id }
        } else {
            emptyList()
        }
        SigneEditorDialog(
            existingSigne = currentSigne,
            existingMedia = existingSigneMedia,
            onDismiss = {
                showSigneDialog = false
                editingSigneItem = null
            },
            onSave = { nom, cat, desc, newPhotos ->
                viewModel.saveSigne(
                    id = currentSigne?.id ?: 0L,
                    nom = nom,
                    categorie = cat,
                    description = desc,
                    photoUris = newPhotos
                )
                showSigneDialog = false
                editingSigneItem = null
            },
            onDeleteMedia = { media ->
                viewModel.deleteMedia(media)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiagnosticMultiSignesTab(
    signesAvecVariants: List<SigneAvecVariants>,
    variantsAvecSignes: List<VariantAvecSignes>,
    selectedSigneIds: Set<Long>,
    onToggleSigne: (Long) -> Unit,
    onClearSelection: () -> Unit,
    onOpenVariant: (Long) -> Unit,
    onCreateVariantFromSelection: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val matchedVariants = remember(variantsAvecSignes, selectedSigneIds) {
        if (selectedSigneIds.isEmpty()) {
            variantsAvecSignes.map { Pair(it, 0) }
        } else {
            variantsAvecSignes
                .map { v ->
                    val matchCount = v.signes.count { selectedSigneIds.contains(it.id) }
                    Pair(v, matchCount)
                }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "1. Sélectionnez un ou plusieurs signes d'appel observés :",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Filtrer les signes d'appel...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true
            )
        }

        item {
            val filteredSignes = signesAvecVariants.filter {
                it.signe.nom.contains(searchQuery, ignoreCase = true) ||
                        it.signe.categorie.contains(searchQuery, ignoreCase = true)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filteredSignes.forEach { item ->
                    val isSelected = selectedSigneIds.contains(item.signe.id)
                    FilterChip(
                        selected = isSelected,
                        onClick = { onToggleSigne(item.signe.id) },
                        label = { Text("${item.signe.nom} (${item.variants.size})") },
                        leadingIcon = if (isSelected) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                }
            }
            if (selectedSigneIds.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onClearSelection) {
                        Text("Réinitialiser (${selectedSigneIds.size})")
                    }
                    FilledTonalButton(onClick = onCreateVariantFromSelection) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Nouveau variant lié")
                    }
                }
            }
        }

        item {
            HorizontalDivider()
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                if (selectedSigneIds.isEmpty()) "Tous les variants enregistrés (${matchedVariants.size})"
                else "Variants correspondants (${matchedVariants.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(matchedVariants) { (variantItem, matchCount) ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenVariant(variantItem.variant.id) },
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            variantItem.variant.titre,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedSigneIds.isNotEmpty()) {
                            Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                Text(
                                    "$matchCount/${selectedSigneIds.size} signe(s)",
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (variantItem.variant.etiologieProbable.isNotBlank()) {
                        Text(
                            "Étiologie : ${variantItem.variant.etiologieProbable}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (variantItem.signes.isNotEmpty()) {
                        Text(
                            "Signes liés : ${variantItem.signes.joinToString { it.nom }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SignesCatalogTab(
    signesAvecVariants: List<SigneAvecVariants>,
    allMedia: List<MediaAttachment>,
    onAddSigne: () -> Unit,
    onEditSigne: (SigneAvecVariants) -> Unit,
    onDeleteSigne: (SigneAppel) -> Unit,
    onAddVariantForSigne: (Long) -> Unit,
    onOpenVariant: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Catalogue des Signes d'appel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(onClick = onAddSigne) {
                    Text("+ Signe")
                }
            }
        }

        items(signesAvecVariants) { item ->
            val photos = allMedia.filter { it.ownerType == "SIGNE" && it.ownerId == item.signe.id }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.signe.nom, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Catégorie : ${item.signe.categorie}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Row {
                            IconButton(onClick = { onEditSigne(item) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Modifier / Ajouter photos")
                            }
                            IconButton(onClick = { onDeleteSigne(item.signe) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Supprimer", tint = Color.Gray)
                            }
                        }
                    }
                    if (item.signe.description.isNotBlank()) {
                        Text(item.signe.description, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                    }
                    if (photos.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            items(photos) { media ->
                                AsyncImage(
                                    model = File(media.filePath),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(84.dp).clip(RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Variants rattachés (${item.variants.size}) :", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    item.variants.forEach { v ->
                        TextButton(
                            onClick = { onOpenVariant(v.id) },
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            Text("→ ${v.titre}")
                        }
                    }
                    OutlinedButton(
                        onClick = { onAddVariantForSigne(item.signe.id) },
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Approfondir avec un variant")
                    }
                }
            }
        }
    }
}

@Composable
fun VariantsLibraryTab(
    variantsAvecSignes: List<VariantAvecSignes>,
    allMedia: List<MediaAttachment>,
    onOpenVariant: (Long) -> Unit,
    onEditVariant: (Long) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = variantsAvecSignes.filter {
        it.variant.titre.contains(query, ignoreCase = true) ||
                it.variant.etiologieProbable.contains(query, ignoreCase = true) ||
                it.variant.lesionsNecropsie.contains(query, ignoreCase = true) ||
                it.variant.traitements.contains(query, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Rechercher variant, lésion, molécule...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true
            )
        }
        items(filtered) { item ->
            val photos = allMedia.filter { it.ownerType == "VARIANT" && it.ownerId == item.variant.id }
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onOpenVariant(item.variant.id) }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(item.variant.titre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onEditVariant(item.variant.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Modifier / Approfondir")
                        }
                    }
                    if (item.variant.etiologieProbable.isNotBlank()) {
                        Text("Étiologie : ${item.variant.etiologieProbable}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (item.variant.sourceReference.isNotBlank()) {
                        Text("Source : ${item.variant.sourceReference}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    }
                    if (photos.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            items(photos) { media ->
                                AsyncImage(
                                    model = File(media.filePath),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VariantDetailScreen(
    item: VariantAvecSignes,
    mediaList: List<MediaAttachment>,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Fiche Variant") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Retour")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Approfondir")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Supprimer")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(item.variant.titre, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            if (item.signes.isNotEmpty()) {
                Text("Signes d'appel associés :", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(item.signes.joinToString(" • ") { it.nom })
            }

            if (mediaList.isNotEmpty()) {
                Text("Photos / Lésions (${mediaList.size}) :", fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(mediaList) { media ->
                        AsyncImage(
                            model = File(media.filePath),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(160.dp).clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }

            InfoSectionCard("Étiologie / Hypothèse diagnostique", item.variant.etiologieProbable)
            InfoSectionCard("Âge / Stade sensible", item.variant.ageCible)
            InfoSectionCard("Lésions d'autopsie / Tableau approfondi", item.variant.lesionsNecropsie)
            InfoSectionCard("Recommandations & Conduite à tenir", item.variant.recommandations)
            InfoSectionCard("Traitements & Protocoles associés", item.variant.traitements)
            InfoSectionCard("Références (Livres / Cas terrain)", item.variant.sourceReference)

            Button(
                onClick = onEdit,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Edit, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Enrichir / Approfondir cette fiche")
            }
        }
    }
}

@Composable
fun InfoSectionCard(title: String, content: String) {
    if (content.isBlank()) return
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(content, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VariantEditorScreen(
    existing: VariantAvecSignes?,
    existingMedia: List<MediaAttachment>,
    allSignes: List<SigneAppel>,
    initialLinkedSignes: Set<Long>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, Set<Long>, List<Uri>) -> Unit,
    onDeleteMedia: (MediaAttachment) -> Unit
) {
    var titre by remember { mutableStateOf(existing?.variant?.titre ?: "") }
    var etiologie by remember { mutableStateOf(existing?.variant?.etiologieProbable ?: "") }
    var ageCible by remember { mutableStateOf(existing?.variant?.ageCible ?: "") }
    var lesions by remember { mutableStateOf(existing?.variant?.lesionsNecropsie ?: "") }
    var recommandations by remember { mutableStateOf(existing?.variant?.recommandations ?: "") }
    var traitements by remember { mutableStateOf(existing?.variant?.traitements ?: "") }
    var source by remember { mutableStateOf(existing?.variant?.sourceReference ?: "") }
    var linkedSignes by remember { mutableStateOf(initialLinkedSignes) }
    var newPhotos by remember { mutableStateOf<List<Uri>>(emptyList()) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        newPhotos = newPhotos + uris
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "Nouveau Variant" else "Approfondir Variant") },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Annuler")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            if (titre.isNotBlank()) {
                                onSave(titre, etiologie, ageCible, lesions, recommandations, traitements, source, linkedSignes, newPhotos)
                            }
                        }
                    ) {
                        Text("ENREGISTRER", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = titre,
                onValueChange = { titre = it },
                label = { Text("Nom du Variant / Entité clinique *") },
                modifier = Modifier.fillMaxWidth()
            )

            Text("Signes d'appel reliés (choix multiple) :", fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                allSignes.forEach { s ->
                    val selected = linkedSignes.contains(s.id)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            linkedSignes = if (selected) linkedSignes - s.id else linkedSignes + s.id
                        },
                        label = { Text(s.nom) }
                    )
                }
            }

            OutlinedTextField(
                value = etiologie,
                onValueChange = { etiologie = it },
                label = { Text("Étiologie probable / Agent pathogène") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = ageCible,
                onValueChange = { ageCible = it },
                label = { Text("Âge / Type de production concerné") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = lesions,
                onValueChange = { lesions = it },
                label = { Text("Lésions d'autopsie & Observations approfondies") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            OutlinedTextField(
                value = recommandations,
                onValueChange = { recommandations = it },
                label = { Text("Recommandations (Biosécurité, prélèvements, élevage)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            OutlinedTextField(
                value = traitements,
                onValueChange = { traitements = it },
                label = { Text("Traitements & Protocoles associés") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            OutlinedTextField(
                value = source,
                onValueChange = { source = it },
                label = { Text("Références (Livre, page, cas réel observé)") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = { galleryLauncher.launch("image/*") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Ajouter des photos (lésions, cas terrain)")
            }

            if (existingMedia.isNotEmpty() || newPhotos.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(existingMedia) { media ->
                        Box {
                            AsyncImage(
                                model = File(media.filePath),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(90.dp).clip(RoundedCornerShape(8.dp))
                            )
                            IconButton(
                                onClick = { onDeleteMedia(media) },
                                modifier = Modifier.align(Alignment.TopEnd).size(24.dp).background(Color.Black.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    items(newPhotos) { uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(90.dp).clip(RoundedCornerShape(8.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SigneEditorDialog(
    existingSigne: SigneAppel?,
    existingMedia: List<MediaAttachment>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, List<Uri>) -> Unit,
    onDeleteMedia: (MediaAttachment) -> Unit
) {
    var nom by remember(existingSigne?.id) { mutableStateOf(existingSigne?.nom ?: "") }
    var categorie by remember(existingSigne?.id) { mutableStateOf(existingSigne?.categorie ?: "Respiratoire") }
    var description by remember(existingSigne?.id) { mutableStateOf(existingSigne?.description ?: "") }
    var newPhotos by remember(existingSigne?.id) { mutableStateOf<List<Uri>>(emptyList()) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        newPhotos = newPhotos + uris
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingSigne == null) "Nouveau Signe d'appel" else "Modifier le Signe d'appel") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = nom,
                    onValueChange = { nom = it },
                    label = { Text("Nom du signe d'appel *") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = categorie,
                    onValueChange = { categorie = it },
                    label = { Text("Appareil / Catégorie") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description clinique") },
                    minLines = 2
                )
                OutlinedButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Ajouter des photos (${newPhotos.size})")
                }
                if (existingMedia.isNotEmpty() || newPhotos.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(existingMedia) { media ->
                            Box {
                                AsyncImage(
                                    model = File(media.filePath),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp))
                                )
                                IconButton(
                                    onClick = { onDeleteMedia(media) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(22.dp)
                                        .background(Color.Black.copy(alpha = 0.6f))
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Supprimer photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                        items(newPhotos) { uri ->
                            AsyncImage(
                                model = uri,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (nom.isNotBlank()) onSave(nom, categorie, description, newPhotos) }
            ) {
                Text(if (existingSigne == null) "Créer" else "Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}
