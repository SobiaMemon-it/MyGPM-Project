package com.example.mygpmadmin.ui.theme.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.mygpmadmin.ui.theme.components.GpmAdminScaffoldLazy

private val Navy=Color(0xFF0D2345);private val Purple=Color(0xFF6C4CE8);private val Blue=Color(0xFF1976D2);private val Mint=Color(0xFF27B98A);private val Coral=Color(0xFFF05B68)
private data class C(val sem:Int,val code:String,val name:String,val unit:String)
@Composable fun CurriculumScreen(navController:NavController,role:String,fullName:String){var sem by remember{mutableIntStateOf(0)};var q by remember{mutableStateOf("")};var showUpload by remember{mutableStateOf(false)};val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){if(it!=null)showUpload=false};val subjects=(1..6).flatMap{listOf(C(it,"NIS","Network Information & Security","5 units"),C(it,"DBMS","Database Management Systems","6 units"),C(it,"PY","Python Programming","6 units"),C(it,"WD","Web Development","5 units"))}.filter{(sem==0||it.sem==sem)&&(q.isBlank()||it.name.contains(q,true)||it.code.contains(q,true))};GpmAdminScaffoldLazy(navController,role,fullName,"Curriculum","curriculum"){
    // Lazy: the filter can yield all 24 subject cards, and composing every row up front
    // made this the most expensive screen in the app to open and scroll.
    LazyColumn(modifier=Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(14.dp),contentPadding=PaddingValues(bottom=10.dp)){
    item(key="title",contentType="header"){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Column{Text("Academic Curriculum",color=Navy,style=MaterialTheme.typography.headlineSmall);Text("Browse all six semesters and search subjects.",color=Navy.copy(alpha=.60f))};Icon(Icons.Default.School,null,tint=Purple,modifier=Modifier.size(34.dp))}}
    item(key="filters",contentType="control"){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){listOf("All","Sem 1","Sem 2","Sem 3","Sem 4","Sem 5","Sem 6").forEachIndexed{i,label->FilterChip(selected=sem==i,onClick={sem=i},label={Text(label)})}}}
    item(key="search",contentType="control"){OutlinedTextField(q,{q=it},Modifier.fillMaxWidth(),singleLine=true,label={Text("Search subjects / subject code")},leadingIcon={Icon(Icons.Default.Search,null)},shape=RoundedCornerShape(18.dp))}
    item(key="upload",contentType="action"){Button(onClick={showUpload=true},modifier=Modifier.fillMaxWidth().height(54.dp),shape=RoundedCornerShape(18.dp),colors=ButtonDefaults.buttonColors(containerColor=Purple)){Icon(Icons.Default.CloudUpload,null);Spacer(Modifier.width(8.dp));Text("Upload / Update Curriculum")}}
    // Keyed by semester+code so switching the semester filter reuses rows that stay
    // on screen, and contentType keeps the four card colours from being compared.
    itemsIndexed(subjects,key={_,s->"${s.sem}:${s.code}"},contentType={_,s->"subject:${s.code}"}){idx,s->val c=listOf(Color(0xFFE9E4FF),Color(0xFFE3F0FF),Color(0xFFDDF7EF),Color(0xFFFFE7EA))[idx%4];Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp)).background(c).clickable { navController.navigate("curriculum_subject/${java.net.URLEncoder.encode(s.code, "UTF-8")}") }.padding(17.dp)){Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha=.72f)),contentAlignment=androidx.compose.ui.Alignment.Center){Text(s.code,color=when(idx%4){0->Purple;1->Blue;2->Mint;else->Coral},style=MaterialTheme.typography.labelLarge)};Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text(s.name,color=Navy,style=MaterialTheme.typography.titleMedium);Text("Semester ${s.sem} • ${s.unit}",color=Navy.copy(alpha=.58f),style=MaterialTheme.typography.bodySmall)};Icon(Icons.Default.ChevronRight,null,tint=Navy.copy(alpha=.55f))}}
    item(key="tip",contentType="footer"){Text("Tip: keep the curriculum records searchable by semester, subject code and title. OCR/page-number search can be added later if the team decides it is needed.",color=Navy.copy(alpha=.50f),style=MaterialTheme.typography.bodySmall)}
    item(key="tail",contentType="footer"){Spacer(Modifier.height(10.dp))}}}
    if(showUpload)AlertDialog(onDismissRequest={showUpload=false},title={Text("Upload curriculum")},text={Column{Text("Choose a curriculum document. Backend Storage and authorization will be connected later.");Spacer(Modifier.height(12.dp));Button(onClick={picker.launch(arrayOf("application/pdf","application/msword","application/vnd.openxmlformats-officedocument.wordprocessingml.document","application/vnd.ms-excel","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.UploadFile,null);Spacer(Modifier.width(8.dp));Text("Choose file")}}},confirmButton={TextButton(onClick={showUpload=false}){Text("Cancel")}})}
