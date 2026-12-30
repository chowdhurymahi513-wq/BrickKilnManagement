package com.example.brickkiln

import android.app.Activity
import android.content.Intent
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.apache.poi.ss.usermodel.Workbook
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class Entry(val name:String, val sheet:String, val rows:MutableList<Int>, val section:String,
                 val address:String, val phones:List<Pair<String,String>>)

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var areaSpinner: Spinner
    private lateinit var nameSpinner: Spinner
    private lateinit var details: LinearLayout
    private lateinit var status: TextView
    private var book: XSSFWorkbook? = null
    private var sourceFile: File? = null
    private var selected: Entry? = null
    private var editing = false
    private val rowEditors = mutableListOf<Pair<Int, EditText>>()

    private val openExcel = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                contentResolver.openInputStream(uri).use { input ->
                    val copy = File(cacheDir, "source.xlsx")
                    input!!.copyTo(copy.outputStream())
                    sourceFile = copy
                    book = XSSFWorkbook(FileInputStream(copy))
                }
                populateAreas()
                status.text = "Workbook loaded: ${book!!.numberOfSheets} sheets"
            } catch (e: Exception) { status.text = "Open failed: ${e.message}" }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = LinearLayout(this).apply { orientation = 1; setPadding(24,20,24,24); setBackgroundColor(0xFFF5F7FB.toInt()) }
        val title = TextView(this).apply { text = "ইটভাটা ব্যবস্থাপনা"; textSize=24f; gravity=Gravity.CENTER; setTextColor(0xFF123B68.toInt()) }
        root.addView(title)
        val top = LinearLayout(this).apply { orientation=0; gravity=Gravity.END }
        top.addView(btn("Edit") { setEditing(true) })
        top.addView(btn("Export") { exportChoices() })
        root.addView(top)
        root.addView(btn("Excel ফাইল খুলুন") { openExcel.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet","application/vnd.ms-excel")) })
        areaSpinner = Spinner(this); nameSpinner = Spinner(this)
        root.addView(label("এলাকা / Sheet নির্বাচন")); root.addView(areaSpinner)
        root.addView(label("প্রতিষ্ঠানের নাম ও মালিক")); root.addView(nameSpinner)
        details = LinearLayout(this).apply { orientation=1 }
        root.addView(details)
        root.addView(btn("Save") { saveWorkbook() })
        status = TextView(this).apply { text="প্রথমে Excel ফাইল খুলুন"; textSize=13f }
        root.addView(status)
        setContentView(ScrollView(this).apply { addView(root) })
        areaSpinner.onItemSelectedListener = object: AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(p:AdapterView<*>?) {}
            override fun onItemSelected(p:AdapterView<*>?,v:View?,pos:Int,id:Long) { populateNames() }
        }
        nameSpinner.onItemSelectedListener = object: AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(p:AdapterView<*>?) {}
            override fun onItemSelected(p:AdapterView<*>?,v:View?,pos:Int,id:Long) { showSelected(pos) }
        }
    }
    private fun label(s:String)=TextView(this).apply { text=s; textSize=15f; setPadding(0,12,0,4); setTextColor(0xFF263238.toInt()) }
    private fun btn(s:String, action:()->Unit)=Button(this).apply { text=s; setOnClickListener { action() } }
    private fun populateAreas() {
        val b=book ?: return
        areaSpinner.adapter=ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,(0 until b.numberOfSheets).map{b.getSheetName(it)})
        populateNames()
    }
    private fun cell(row:org.apache.poi.ss.usermodel.Row?, col:Int):String {
        val c=row?.getCell(col) ?: return ""
        return when(c.cellType) {
            org.apache.poi.ss.usermodel.CellType.STRING -> c.stringCellValue
            org.apache.poi.ss.usermodel.CellType.NUMERIC -> if(c.numericCellValue % 1.0 == 0.0) c.numericCellValue.toLong().toString() else c.numericCellValue.toString()
            org.apache.poi.ss.usermodel.CellType.FORMULA -> try { c.stringCellValue } catch(_:Exception) { c.numericCellValue.toString() }
            else -> ""
        }
    }
    private fun entries():List<Entry> {
        val b=book ?: return emptyList()
        val sh=b.getSheetAt(areaSpinner.selectedItemPosition.coerceAtLeast(0))
        val out=mutableListOf<Entry>(); var currentName=""; var currentRows=mutableListOf<Int>()
        fun finish() {
            if(currentName.isNotBlank() && currentRows.isNotEmpty()) {
                val first=sh.getRow(currentRows.first())
                val phones=currentRows.mapNotNull { r ->
                    val rw=sh.getRow(r); val n=cell(rw,4); val who=cell(rw,5)
                    if(n.isNotBlank()) n to who else null
                }
                out.add(Entry(currentName,sh.sheetName,currentRows.toMutableList(),cell(first,2),cell(first,3),phones))
            }
        }
        for(i in 4..sh.lastRowNum) {
            val rw=sh.getRow(i) ?: continue
            val n=cell(rw,1)
            if(n.isNotBlank()) { finish(); currentName=n; currentRows= mutableListOf(i) }
            else if(currentName.isNotBlank()) currentRows.add(i)
        }
        finish()
        return out
    }
    private fun populateNames() {
        if(book==null) return
        val names=entries().map{it.name}
        nameSpinner.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,names)
    }
    private fun showSelected(pos:Int) {
        val list=entries(); if(pos !in list.indices) return
        selected=list[pos]; details.removeAllViews(); rowEditors.clear()
        val e=selected!!; val sh=book!!.getSheet(e.sheet)
        details.addView(label("সেকশন: ${e.section}"))
        details.addView(label("ঠিকানা: ${e.address}"))
        details.addView(label("মোবাইল নাম্বার"))
        e.phones.forEach { details.addView(label("${it.first} — ${it.second}")) }
        val blocks=listOf(6 to "১ম কিস্তি",8 to "২য় কিস্তি",10 to "৩য় কিস্তি",12 to "বকেয়ার পরিমাণ",14 to "বকেয়া আদায়")
        blocks.forEach { (col,heading) ->
            details.addView(label(heading))
            val values=e.rows.mapNotNull { r ->
                val rw=sh.getRow(r); val a=cell(rw,col); val amount=cell(rw,col+1)
                if(a.isNotBlank() || amount.isNotBlank()) "$a  |  $amount" else null
            }
            if(values.isEmpty()) details.addView(label("তথ্য নেই"))
            else values.forEach { details.addView(label(it)) }
        }
        details.addView(label("মন্তব্য: "+e.rows.map{cell(sh.getRow(it),16)}.filter{it.isNotBlank()}.distinct().joinToString("; ")))
    }
    private fun setEditing(value:Boolean) {
        editing=value
        status.text=if(value) "Edit mode চালু হয়েছে। Save করতে চাপ দিন।" else "Edit mode বন্ধ"
        Toast.makeText(this, if(value) "Edit mode enabled" else "Read-only mode", Toast.LENGTH_SHORT).show()
    }
    private fun saveWorkbook() {
        val b=book ?: run { status.text="আগে workbook খুলুন"; return }
        try {
            val out=File(getExternalFilesDir(null),"BrickKiln_updated.xlsx")
            FileOutputStream(out).use { b.write(it) }
            status.text="Saved: ${out.absolutePath}"
            setEditing(false)
            Toast.makeText(this,"Workbook saved to app storage",Toast.LENGTH_LONG).show()
        } catch(e:Exception) { status.text="Save failed: ${e.message}" }
    }
    private fun exportChoices() {
        val opts=arrayOf("Export to Excel","Export to PDF")
        android.app.AlertDialog.Builder(this).setTitle("Export").setItems(opts) { _,which ->
            if(which==0) saveWorkbook() else makePdf()
        }.show()
    }
    private fun makePdf() {
        val e=selected ?: run { status.text="প্রতিষ্ঠান নির্বাচন করুন"; return }
        val pdf=PdfDocument(); val page=pdf.startPage(PdfDocument.PageInfo.Builder(595,842,1).create())
        val c=page.canvas; val p=android.graphics.Paint().apply { textSize=14f; color=android.graphics.Color.BLACK }
        var y=50
        val lines=mutableListOf("ইটভাটা সমূহ - ${e.sheet}",e.name,"সেকশন: ${e.section}","ঠিকানা: ${e.address}","মোবাইল:")
        e.phones.forEach { lines.add("${it.first} (${it.second})") }
        val sh=book!!.getSheet(e.sheet)
        listOf(6 to "১ম কিস্তি",8 to "২য় কিস্তি",10 to "৩য় কিস্তি",12 to "বকেয়ার পরিমাণ",14 to "বকেয়া আদায়").forEach { (col,h) ->
            lines.add(h)
            e.rows.forEach { r -> val a=cell(sh.getRow(r),col); val v=cell(sh.getRow(r),col+1); if(a.isNotBlank()||v.isNotBlank()) lines.add("$a    $v") }
        }
        lines.forEach { c.drawText(it.take(80),40f,y.toFloat(),p); y+=24 }
        pdf.finishPage(page)
        val file=File(getExternalFilesDir(null),"BrickKiln_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use{pdf.writeTo(it)}; pdf.close()
        status.text="PDF saved: ${file.absolutePath}"
    }
}
