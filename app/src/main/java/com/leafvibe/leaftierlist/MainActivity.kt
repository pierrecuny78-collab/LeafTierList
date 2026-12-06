package com.leafvibe.leaftierlist

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private data class Tier(val id:String,val name:String,val colour:Long,val ids:List<String> = emptyList())
private data class Board(val id:String,val title:String,val category:String,val tiers:List<Tier>)
private data class Asset(val id:String,val title:String,val category:String,val description:String,val notes:String,val image:String,val favorite:Boolean = false)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs=getSharedPreferences("leaftierlist",MODE_PRIVATE)
        val initialAssets=readAssets(prefs.getString("assets",null))
        val initialBoards=readBoards(prefs.getString("boards",null))
        val initialCategoryColours=readCategoryColours(prefs.getString("category_colours",null))
        setContent {
            var assets by remember { mutableStateOf(initialAssets) }
            var boards by remember { mutableStateOf(initialBoards) }
            var categoryColours by remember { mutableStateOf(initialCategoryColours) }
            fun save(a:List<Asset> = assets,b:List<Board> = boards) {
                prefs.edit().putString("assets",writeAssets(a)).putString("boards",writeBoards(b)).apply()
                assets=a; boards=b
            }
            fun saveCategoryColours(next:Map<String,Long>) { prefs.edit().putString("category_colours",writeCategoryColours(next)).apply(); categoryColours=next }
            LeafApp(assets,boards,categoryColours,::save,::saveCategoryColours) { source ->
                val file=File(filesDir,"leaf_"+System.currentTimeMillis()+".img")
                contentResolver.openInputStream(Uri.parse(source))?.use { input -> file.outputStream().use { input.copyTo(it) } }
                file.absolutePath
            }
        }
    }
}

@Composable
private fun LeafApp(assets:List<Asset>,boards:List<Board>,categoryColours:Map<String,Long>,save:(List<Asset>,List<Board>)->Unit,saveCategoryColours:(Map<String,Long>)->Unit,copyImage:(String)->String) {
    var page by remember { mutableIntStateOf(0) }
    val cycleAccent = LeafColour.Accent
    val cycleBackground = LeafColour.Background
    val cycleSurface = LeafColour.Surface
    val cycleSurfaceAlt = LeafColour.SurfaceAlt
    var openBoard by remember { mutableStateOf<String?>(null) }
    var openAsset by remember { mutableStateOf<String?>(null) }
    var boardDialog by remember { mutableStateOf(false) }
    var boardEdit by remember { mutableStateOf<String?>(null) }
    var boardName by remember { mutableStateOf("") }
    var boardCategory by remember { mutableStateOf("Mes classements") }
    var assetDialog by remember { mutableStateOf(false) }
    var assetEdit by remember { mutableStateOf<String?>(null) }
    var assetName by remember { mutableStateOf("") }
    var assetCategory by remember { mutableStateOf("Divers") }
    var description by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var image by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var addAsset by remember { mutableStateOf<String?>(null) }
    var targetBoard by remember { mutableStateOf("") }
    var targetTier by remember { mutableIntStateOf(0) }
    var categoryDialog by remember { mutableStateOf(false) }
    var categoryManager by remember { mutableStateOf(false) }
    var categoryName by remember { mutableStateOf("") }
    var categoryRenameFrom by remember { mutableStateOf<String?>(null) }
    var boardCategoryFilter by remember { mutableStateOf("Tout") }
    var libraryCategoryFilter by remember { mutableStateOf("Tout") }
    var librarySelectMode by remember { mutableStateOf(false) }
    var selectedAssetIds by remember { mutableStateOf(setOf<String>()) }
    var editingCategory by remember { mutableStateOf("Divers") }
    var categoryColour by remember { mutableLongStateOf(0xFF206B4D) }
    var editingTierBoard by remember { mutableStateOf<String?>(null) }
    var editingTierId by remember { mutableStateOf<String?>(null) }
    var tierColour by remember { mutableLongStateOf(0xFFE53935) }
    var sortLibraryAZ by remember { mutableStateOf(false) }
    var favoritesOnly by remember { mutableStateOf(false) }
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 420
    val sidePadding = if (compact) 8.dp else 14.dp
    val categoryPalette=listOf(0xFFB71C1C,0xFFE53935,0xFFEF6C00,0xFFFF9800,0xFFFFC107,0xFFFDD835,0xFF9CCC65,0xFF66BB6A,0xFF2E7D32,0xFF1B5E20,0xFF8D6E63,0xFF6D4C41,0xFF795548,0xFFBCAAA4,0xFF607D8B,0xFF455A64)
    fun categoryTint(name:String):Color {
        val saved=categoryColours[name]
        val palette=categoryPalette
        val chosen=if(saved==null||saved==0xFF22C55E) palette[name.hashCode().ushr(1)%palette.size] else saved
        return Color(chosen)
    }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if(uri!=null) { image=copyImage(uri.toString()); if(assetName.isBlank()) assetName="Nouvelle image" }
    }
    val board=boards.firstOrNull { it.id==openBoard }
    val asset=assets.firstOrNull { it.id==openAsset }

    MaterialTheme(colorScheme=lightColorScheme(primary=cycleAccent,background=cycleBackground,surface=cycleSurface,onBackground=LeafColour.Text,onSurface=LeafColour.Text)) {
        Scaffold(containerColor=cycleBackground,topBar={
            Column(Modifier.fillMaxWidth().padding(if(compact) 9.dp else 16.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("LeafTierList",fontSize=if(compact) 21.sp else 25.sp,fontWeight=FontWeight.Bold)
                        Text("Classe • Compare • Conserve",color=cycleAccent,fontSize=12.sp)
                    }
                    Icon(Icons.Default.FilterList,null,tint=cycleAccent)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("Rechercher…")},leadingIcon={Icon(Icons.Default.Search,null)})
            }
        },bottomBar={
            NavigationBar(containerColor=cycleSurface) {
                NavigationBarItem(page==0,{page=0;openBoard=null},icon={Icon(Icons.Default.Dashboard,null)},label={Text("Tableaux")})
                NavigationBarItem(page==1,{page=1;openBoard=null},icon={Icon(Icons.Default.Collections,null)},label={Text("LeafLibrary")})
            }
        }) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).padding(horizontal=sidePadding)) {
                if(board!=null) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        IconButton(onClick={openBoard=null}) { Icon(Icons.Default.ArrowBack,null) }
                        Column(Modifier.weight(1f)) { Text(board.title,fontWeight=FontWeight.Bold,fontSize=19.sp); Text(board.category,color=LeafColour.Muted,fontSize=11.sp) }
                        IconButton(onClick={boardEdit=board.id;boardName=board.title;boardCategory=board.category;boardDialog=true}) { Icon(Icons.Default.Edit,null) }
                        IconButton(onClick={save(assets,boards.filterNot{it.id==board.id});openBoard=null}) { Icon(Icons.Default.Delete,null,tint=Color.Red) }
                    }
                    Text("CLASSEMENT PAR COULEUR",color=cycleAccent,fontWeight=FontWeight.Bold,fontSize=11.sp)
                    LazyColumn(verticalArrangement=Arrangement.spacedBy(7.dp),contentPadding=PaddingValues(vertical=10.dp)) {
                        items(board.tiers.size) { index ->
                            val tier=board.tiers[index]
                            Row(Modifier.fillMaxWidth().heightIn(min=if(compact) 78.dp else 94.dp).background(Color(tier.colour).copy(alpha=0.27f),RoundedCornerShape(12.dp)).border(1.5.dp,Color(tier.colour),RoundedCornerShape(12.dp)).padding(6.dp)) {
                                Column(Modifier.width(if(compact) 68.dp else 86.dp).fillMaxHeight().padding(horizontal=4.dp),horizontalAlignment=Alignment.Start,verticalArrangement=Arrangement.Center) {
                                    Text(tier.name,color=Color.White,fontWeight=FontWeight.Bold,fontSize=if(compact)9.sp else 11.sp,maxLines=2,modifier=Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp)).background(Color(tier.colour)).clickable{editingTierBoard=board.id;editingTierId=tier.id;tierColour=tier.colour}.padding(horizontal=5.dp,vertical=6.dp))
                                }
                                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(start=4.dp),verticalAlignment=Alignment.CenterVertically) {
                                    tier.ids.mapNotNull { id->assets.firstOrNull{it.id==id} }.forEach { item ->
                                        Column(Modifier.padding(end=7.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                            if(item.image.isNotBlank()) AsyncImage(item.image,item.title,Modifier.size(if(compact) 48.dp else 60.dp).border(2.dp,categoryTint(item.category),RoundedCornerShape(8.dp)).clip(RoundedCornerShape(8.dp)).clickable{openAsset=item.id})
                                            else Box(Modifier.size(if(compact) 48.dp else 60.dp).background(cycleSurfaceAlt,RoundedCornerShape(8.dp)).clickable{openAsset=item.id},contentAlignment=Alignment.Center){Icon(Icons.Default.Image,null)}
                                            Text(item.title,fontSize=9.sp,maxLines=1)
                                            Row(verticalAlignment=Alignment.CenterVertically) {
                                                if(index>0) IconButton(onClick={moveAsset(board,item.id,index,index-1,assets,boards,save)},modifier=Modifier.size(26.dp)){Icon(Icons.Default.KeyboardArrowUp,null)}
                                                if(index<board.tiers.lastIndex) IconButton(onClick={moveAsset(board,item.id,index,index+1,assets,boards,save)},modifier=Modifier.size(26.dp)){Icon(Icons.Default.KeyboardArrowDown,null)}
                                                IconButton(onClick={
                                                    val cleaned=board.tiers.mapIndexed{i,t->if(i==index)t.copy(ids=t.ids.filterNot{it==item.id})else t}
                                                    save(assets,boards.map{if(it.id==board.id)it.copy(tiers=cleaned)else it})
                                                },modifier=Modifier.size(26.dp)){Icon(Icons.Default.Close,null,tint=LeafColour.Brown)}
                                            }
                                        }
                                    }
                                    TextButton(onClick={openBoard=null;page=1}) { Icon(Icons.Default.Add,null);Text("Image") }
                                }
                            }
                        }
                    }
                    Text("Ajoute une image depuis LeafLibrary, puis sélectionne ce tableau.",color=LeafColour.Muted,fontSize=11.sp)
                } else when(page) {
                    0 -> {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Text("MES TABLEAUX",color=cycleAccent,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
                            FilledTonalButton(onClick={boardEdit=null;boardName="";boardCategory="Mes classements";boardDialog=true}){Icon(Icons.Default.Add,null);Text("Créer")}
                        }
                        val boardCategories=listOf("Tout")+boards.map{it.category}.distinct().sorted()
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            boardCategories.forEach { cat -> FilterChip(selected=boardCategoryFilter==cat,onClick={boardCategoryFilter=cat},label={Text(cat)}) }
                        }
                        val grouped=boards.filter{(boardCategoryFilter=="Tout"||it.category==boardCategoryFilter)&&(it.title.contains(query,true)||it.category.contains(query,true))}.groupBy{it.category}
                        LazyColumn(verticalArrangement=Arrangement.spacedBy(9.dp),contentPadding=PaddingValues(vertical=10.dp)) {
                            grouped.forEach { (category,list) ->
                                item { Text(category,color=LeafColour.Muted,fontWeight=FontWeight.SemiBold) }
                                items(list,key={it.id}) { b ->
                                    Row(Modifier.fillMaxWidth().background(cycleSurface,RoundedCornerShape(14.dp)).clickable{openBoard=b.id}.padding(13.dp),verticalAlignment=Alignment.CenterVertically) {
                                        Icon(Icons.Default.ViewKanban,null,tint=cycleAccent)
                                        Column(Modifier.weight(1f).padding(horizontal=10.dp)){Text(b.title,fontWeight=FontWeight.Bold);Text(b.tiers.sumOf{it.ids.size}.toString()+" image(s)",color=LeafColour.Muted,fontSize=11.sp)}
                                        IconButton(onClick={save(assets,boards+b.copy(id="board_"+System.currentTimeMillis(),title=b.title+" (copie)"))}){Icon(Icons.Default.ContentCopy,null,tint=cycleAccent)}
                                        IconButton(onClick={boardEdit=b.id;boardName=b.title;boardCategory=b.category;boardDialog=true}){Icon(Icons.Default.Edit,null)}
                                        IconButton(onClick={save(assets,boards.filterNot{it.id==b.id})}){Icon(Icons.Default.DeleteOutline,null,tint=Color.Red)}
                                    }
                                }
                            }
                            if(grouped.isEmpty()) item { Empty("Aucun tableau. Crée ton premier classement.") }
                        }
                    }
                    1 -> {
                        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                            Text("LeafLibrary",color=cycleAccent,fontWeight=FontWeight.Bold,fontSize=18.sp,maxLines=1,softWrap=false)
                            Text(if(sortLibraryAZ)"Tri : A → Z" else "Tri : plus récentes",color=LeafColour.Muted,fontSize=11.sp,maxLines=1,softWrap=false)
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                                IconButton(onClick={categoryManager=true}){Icon(Icons.Default.Folder,null,tint=cycleAccent)}
                                IconButton(onClick={sortLibraryAZ=!sortLibraryAZ}){Icon(Icons.Default.SortByAlpha,null,tint=cycleAccent)}
                                IconButton(onClick={favoritesOnly=!favoritesOnly}){Icon(if(favoritesOnly)Icons.Default.Star else Icons.Default.StarBorder,null,tint=if(favoritesOnly) LeafColour.Green else cycleAccent)}
                                Spacer(Modifier.weight(1f))
                                FilledTonalButton(onClick={assetEdit=null;assetName="";assetCategory="Divers";description="";notes="";image="";assetDialog=true}){Icon(Icons.Default.Add,null);Text("Importer",maxLines=1,softWrap=false)}
                            }
                        }
                        val libraryCategories=listOf("Tout")+assets.map{it.category}.distinct().sorted()
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            libraryCategories.forEach { cat -> FilterChip(selected=libraryCategoryFilter==cat,onClick={libraryCategoryFilter=cat},label={Text(cat)}) }
                        }
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Text(if(librarySelectMode)"${selectedAssetIds.size} sélectionné(s)" else "100 carrés par rangée",Modifier.weight(1f),color=LeafColour.Muted,fontSize=11.sp)
                            TextButton(onClick={librarySelectMode=!librarySelectMode;selectedAssetIds=emptySet()}){Text(if(librarySelectMode)"Terminer" else "Sélectionner")}
                            if(librarySelectMode) TextButton(onClick={save(assets.filterNot{it.id in selectedAssetIds},boards.map{b->b.copy(tiers=b.tiers.map{t->t.copy(ids=t.ids.filterNot{it in selectedAssetIds})})});selectedAssetIds=emptySet();librarySelectMode=false}){Text("Supprimer")}
                        }
                        val visible=assets.filter{(libraryCategoryFilter=="Tout"||it.category==libraryCategoryFilter)&&(!favoritesOnly||it.favorite)&&(it.title.contains(query,true)||it.category.contains(query,true)||it.description.contains(query,true)||it.notes.contains(query,true))}.let{if(sortLibraryAZ)it.sortedBy{a->a.title.lowercase()}else it.sortedByDescending{a->a.id.substringAfterLast("_").toLongOrNull()?:0L}}
                        val rows=visible.chunked(100)
                        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(vertical=10.dp)) {
                            items(rows.size) { rowIndex ->
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                    rows[rowIndex].forEach { item ->
                                        Column(Modifier.width(72.dp).background(if(item.id in selectedAssetIds)cycleSurfaceAlt else cycleSurface,RoundedCornerShape(9.dp)).border(if(item.id in selectedAssetIds)2.dp else 1.dp,if(item.id in selectedAssetIds)cycleAccent else categoryTint(item.category),RoundedCornerShape(9.dp)).clickable {
                                            if(librarySelectMode) selectedAssetIds=if(item.id in selectedAssetIds)selectedAssetIds-item.id else selectedAssetIds+item.id else openAsset=item.id
                                        }.padding(4.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                            Box(Modifier.size(62.dp)) {
                                                if(item.image.isNotBlank()) AsyncImage(item.image,item.title,Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp))) else Box(Modifier.fillMaxSize().background(cycleSurfaceAlt,RoundedCornerShape(6.dp)),contentAlignment=Alignment.Center){Icon(Icons.Default.Image,null)}
                                                if(item.favorite) Icon(Icons.Default.Star,null,Modifier.align(Alignment.TopEnd).padding(2.dp),tint=Color(0xFFFFC107))
                                            }
                                            Text(item.title,fontWeight=FontWeight.SemiBold,fontSize=9.sp,maxLines=1)
                                            Text(item.category,color=categoryTint(item.category),fontSize=8.sp,maxLines=1)
                                        }
                                    }
                                }
                            }
                            if(visible.isEmpty()) item { Empty("Aucune image dans cette catégorie. Importe une image.") }
                        }
                    }
                }
            }
        }

        if(categoryManager) AlertDialog(onDismissRequest={categoryManager=false},title={Text("Gérer les catégories")},text={
            Column(Modifier.heightIn(max=420.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(categoryName,{categoryName=it},label={Text(if(categoryRenameFrom==null)"Nouvelle catégorie" else "Nom de la catégorie")},singleLine=true)
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick={
                        val n=categoryName.trim()
                        if(n.isNotBlank()) {
                            val old=categoryRenameFrom
                            if(old==null) {
                                if((assets.map{it.category}+categoryColours.keys).none{it.equals(n,true)}) saveCategoryColours(categoryColours+(n to categoryPalette[n.hashCode().ushr(1)%categoryPalette.size]))
                            } else if(!n.equals(old,true)) {
                                save(assets.map{if(it.category==old)it.copy(category=n)else it},boards)
                                saveCategoryColours((categoryColours-old)+(n to (categoryColours[old]?:categoryPalette[old.hashCode().ushr(1)%categoryPalette.size])))
                            }
                            categoryName="";categoryRenameFrom=null
                        }
                    }){Text(if(categoryRenameFrom==null)"Créer" else "Renommer")}
                    TextButton(onClick={categoryName="";categoryRenameFrom=null}){Text("Nouveau")}
                }
                (assets.map{it.category}+categoryColours.keys).distinct().sorted().forEach { cat ->
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Text(cat,Modifier.weight(1f))
                        IconButton(onClick={editingCategory=cat;categoryColour=categoryColours[cat]?:categoryPalette[cat.hashCode().ushr(1)%categoryPalette.size];categoryDialog=true}){Icon(Icons.Default.Palette,null,tint=categoryTint(cat))}
                        IconButton(onClick={categoryName=cat;categoryRenameFrom=cat}){Icon(Icons.Default.Edit,null)}
                        IconButton(onClick={
                            save(assets.map{if(it.category==cat)it.copy(category="Divers")else it},boards)
                            saveCategoryColours(categoryColours-cat)
                        }){Icon(Icons.Default.DeleteOutline,null,tint=Color.Red)}
                    }
                }
            }
        },confirmButton={TextButton(onClick={categoryManager=false;categoryName="";categoryRenameFrom=null}){Text("Terminé")}})

        if(categoryDialog) AlertDialog(onDismissRequest={categoryDialog=false},title={Text("Personnaliser la catégorie")},text={ Column(verticalArrangement=Arrangement.spacedBy(10.dp)) { Text("Couleur de bordure pour « $editingCategory »"); Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) { categoryPalette.forEach { c -> Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(Color(c)).border(if(categoryColour==c)3.dp else 1.dp,if(categoryColour==c)Color.White else LeafColour.Muted,RoundedCornerShape(8.dp)).clickable{categoryColour=c}) } }; Text("Cette couleur encadre automatiquement les images de cette catégorie.",color=LeafColour.Muted,fontSize=12.sp) } },confirmButton={TextButton(onClick={saveCategoryColours(categoryColours+ (editingCategory to categoryColour));categoryDialog=false}){Text("Appliquer")}},dismissButton={TextButton(onClick={categoryDialog=false}){Text("Annuler")}})


        if(editingTierBoard!=null && editingTierId!=null) AlertDialog(
            onDismissRequest={editingTierBoard=null;editingTierId=null},
            title={Text("Couleur du niveau")},
            text={Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
                Text("Choisis une couleur pour ce niveau.")
                categoryPalette.chunked(8).forEach{line->Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){
                    line.forEach{c->Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(Color(c)).border(if(tierColour==c)3.dp else 1.dp,Color.White,RoundedCornerShape(8.dp)).clickable{tierColour=c})}
                }}
            }},
            confirmButton={TextButton(onClick={
                val b=boards.firstOrNull{it.id==editingTierBoard}
                if(b!=null){val ts=b.tiers.map{if(it.id==editingTierId)it.copy(colour=tierColour)else it};save(assets,boards.map{if(it.id==b.id)it.copy(tiers=ts)else it})}
                editingTierBoard=null;editingTierId=null
            }){Text("Appliquer")}},
            dismissButton={TextButton(onClick={editingTierBoard=null;editingTierId=null}){Text("Annuler")}}
        )

        if(boardDialog) AlertDialog(onDismissRequest={boardDialog=false},title={Text(if(boardEdit==null)"Créer un tableau" else "Modifier le tableau")},text={
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                OutlinedTextField(boardName,{boardName=it},label={Text("Nom du tableau")})
                OutlinedTextField(boardCategory,{boardCategory=it},label={Text("Catégorie du tableau")})
            }
        },confirmButton={TextButton(onClick={
            if(boardName.isNotBlank()){
                val id=boardEdit?:("board_"+System.currentTimeMillis())
                val old=boards.firstOrNull{it.id==id}
                val next=if(old==null) boards+Board(id,boardName.trim(),boardCategory.trim().ifBlank{"Sans catégorie"},defaultTiers()) else boards.map{if(it.id==id)it.copy(title=boardName.trim(),category=boardCategory.trim())else it}
                save(assets,next)
            };boardDialog=false
        }){Text("Enregistrer")}},dismissButton={TextButton(onClick={boardDialog=false}){Text("Annuler")}})

        if(assetDialog) AlertDialog(onDismissRequest={assetDialog=false},title={Text("Fiche image")},text={
            Column(Modifier.heightIn(max=480.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
                if(image.isNotBlank()) AsyncImage(image,null,Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(10.dp)))
                OutlinedButton(onClick={picker.launch("image/*")},Modifier.fillMaxWidth()){Icon(Icons.Default.AddPhotoAlternate,null);Text("Choisir une image")}
                OutlinedTextField(assetName,{assetName=it},label={Text("Titre")})
                OutlinedTextField(assetCategory,{assetCategory=it},label={Text("Catégorie d'image")})
                OutlinedTextField(description,{description=it},label={Text("Description")},minLines=2)
                OutlinedTextField(notes,{notes=it},label={Text("Notes personnelles")},minLines=2)
            }
        },confirmButton={TextButton(onClick={
            if(assetName.isNotBlank()){
                val id=assetEdit?:("asset_"+System.currentTimeMillis())
                val previous=assets.firstOrNull{it.id==id}; val item=Asset(id,assetName.trim(),assetCategory.trim().ifBlank{"Divers"},description.trim(),notes.trim(),image,previous?.favorite?:false)
                save(if(assetEdit==null)assets+item else assets.map{if(it.id==id)item else it},boards)
            };assetDialog=false
        }){Text("Enregistrer")}},dismissButton={TextButton(onClick={assetDialog=false}){Text("Annuler")}})

        if(asset!=null) AlertDialog(onDismissRequest={openAsset=null},title={Text(asset.title)},text={
            Column(verticalArrangement=Arrangement.spacedBy(7.dp)){
                if(asset.image.isNotBlank()) AsyncImage(asset.image,null,Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(10.dp)))
                Text(asset.category,color=cycleAccent)
                Text(asset.description.ifBlank{"Aucune description."})
                Text("Notes : "+asset.notes.ifBlank{"Aucune note."},color=LeafColour.Muted)
            }
        },confirmButton={TextButton(onClick={
            assetEdit=asset.id;assetName=asset.title;assetCategory=asset.category;description=asset.description;notes=asset.notes;image=asset.image;openAsset=null;assetDialog=true
        }){Text("Modifier")}},dismissButton={
            Row {
                TextButton(onClick={addAsset=asset.id;openAsset=null;targetBoard=boards.firstOrNull()?.id.orEmpty();targetTier=0}){Text("Ajouter à un tableau")}
                TextButton(onClick={openAsset=null}){Text("Fermer")}
            }
        })

        if(addAsset!=null) {
            val chosen=boards.firstOrNull{it.id==targetBoard}
            AlertDialog(onDismissRequest={addAsset=null},title={Text("Ajouter au tableau")},text={
                Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
                    boards.forEach{b->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(targetBoard==b.id,{targetBoard=b.id;targetTier=0});Text(b.title)}}
                    chosen?.tiers?.forEachIndexed{i,t->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(targetTier==i,{targetTier=i});Box(Modifier.size(20.dp).background(Color(t.colour),RoundedCornerShape(4.dp)));Text(t.name)}}
                }
            },confirmButton={TextButton(onClick={
                if(chosen!=null&&targetTier in chosen.tiers.indices){
                    val selectedId=addAsset!!
                    // One asset may appear only once in a given board: moving it removes prior placements.
                    val tiers=chosen.tiers.mapIndexed{i,t->
                        val without=t.ids.filterNot{it==selectedId}
                        if(i==targetTier)t.copy(ids=without+selectedId) else t.copy(ids=without)
                    }
                    save(assets,boards.map{if(it.id==chosen.id)it.copy(tiers=tiers)else it})
                };addAsset=null
            }){Text("Ajouter")}},dismissButton={TextButton(onClick={addAsset=null}){Text("Annuler")}})
        }
    }
}

private fun moveAsset(board:Board,id:String,from:Int,to:Int,assets:List<Asset>,boards:List<Board>,save:(List<Asset>,List<Board>)->Unit){
    if(to !in board.tiers.indices)return
    val updated=board.tiers.mapIndexed{i,t->when(i){from->t.copy(ids=t.ids-id);to->t.copy(ids=t.ids+id);else->t}}
    save(assets,boards.map{if(it.id==board.id)it.copy(tiers=updated)else it})
}
@Composable private fun Empty(label:String){Box(Modifier.fillMaxWidth().padding(25.dp),contentAlignment=Alignment.Center){Text(label,color=LeafColour.Muted)}}
private fun defaultTiers()=listOf(
    Tier("t1","Rouge",0xFFE53935),Tier("t2","Orange",0xFFFB8C00),Tier("t3","Jaune",0xFFFDD835),
    Tier("t4","Jaune-vert",0xFFAED581),Tier("t5","Vert clair",0xFF66BB6A),Tier("t6","Vert",0xFF43A047),Tier("t7","Vert foncé",0xFF1B5E20)
)
private fun writeCategoryColours(map:Map<String,Long>)=JSONObject().apply{map.forEach{(k,v)->put(k,v)}}.toString()
private fun readCategoryColours(raw:String?):Map<String,Long> =runCatching{val j=JSONObject(raw?: "{}");j.keys().asSequence().associateWith{j.optLong(it,0xFF22C55E)}}.getOrDefault(emptyMap())
private fun writeAssets(list:List<Asset>)=JSONArray().apply{list.forEach{put(JSONObject().put("id",it.id).put("title",it.title).put("category",it.category).put("description",it.description).put("notes",it.notes).put("image",it.image).put("favorite",it.favorite))}}.toString()
private fun readAssets(raw:String?): List<Asset> =runCatching{val a=JSONArray(raw?: "[]");(0 until a.length()).map{a.getJSONObject(it).let{j->Asset(j.optString("id"),j.optString("title"),j.optString("category"),j.optString("description"),j.optString("notes"),j.optString("image"),j.optBoolean("favorite",false))}}}.getOrDefault(emptyList())
private fun writeBoards(list:List<Board>)=JSONArray().apply{list.forEach{b->val ts=JSONArray().apply{b.tiers.forEach{t->put(JSONObject().put("id",t.id).put("name",t.name).put("colour",t.colour).put("ids",JSONArray(t.ids)))}};put(JSONObject().put("id",b.id).put("title",b.title).put("category",b.category).put("tiers",ts))}}.toString()
private fun readBoards(raw:String?): List<Board> =runCatching{val a=JSONArray(raw?: "[]");(0 until a.length()).map{a.getJSONObject(it).let{b->val ts=b.optJSONArray("tiers")?:JSONArray();val tiers=(0 until ts.length()).map{ts.getJSONObject(it).let{t->val ids=t.optJSONArray("ids")?:JSONArray();Tier(t.optString("id"),t.optString("name"),t.optLong("colour"),(0 until ids.length()).map{ids.getString(it)})}};Board(b.optString("id"),b.optString("title"),b.optString("category"),tiers)}}}.getOrDefault(emptyList())
