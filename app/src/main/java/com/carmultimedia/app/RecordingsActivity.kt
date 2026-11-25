package com.carmultimedia.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import java.io.File

/** Λίστα εγγραφών dashcam: αναπαραγωγή, κλείδωμα, κοινοποίηση, διαγραφή. */
class RecordingsActivity : AppCompatActivity() {

    private var showLocked = false
    private var files: List<File> = emptyList()
    private val adapter = FileAdapter()
    private lateinit var emptyText: TextView
    private lateinit var infoText: TextView
    private lateinit var allButton: Button
    private lateinit var lockedButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_recordings)
        title = "Εγγραφές dashcam"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        emptyText = findViewById(R.id.empty)
        infoText = findViewById(R.id.info)
        allButton = findViewById(R.id.btn_all)
        lockedButton = findViewById(R.id.btn_locked)
        val list = findViewById<ListView>(R.id.list)
        list.adapter = adapter
        list.setOnItemClickListener { _, _, position, _ -> play(files[position]) }
        list.setOnItemLongClickListener { _, _, position, _ ->
            showOptions(files[position])
            true
        }
        allButton.setOnClickListener { showLocked = false; reload() }
        lockedButton.setOnClickListener { showLocked = true; reload() }
    }

    override fun onResume() {
        super.onResume()
        reload()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun reload() {
        files = (if (showLocked) DashcamStorage.lockedFiles(this) else DashcamStorage.normalFiles(this))
            .sortedByDescending { it.lastModified() }
        adapter.notifyDataSetChanged()
        emptyText.visibility = if (files.isEmpty()) View.VISIBLE else View.GONE
        allButton.alpha = if (showLocked) 0.5f else 1f
        lockedButton.alpha = if (showLocked) 1f else 0.5f
        val total = files.sumOf { it.length() }
        infoText.text = "${files.size} αρχεία · ${formatSize(total)} · ${DashcamStorage.baseDir(this).absolutePath}\n" +
            "Πάτα για προβολή, κράτα πατημένο για επιλογές."
    }

    private fun isBusy(f: File) = DashcamService.instance?.currentFile?.absolutePath == f.absolutePath

    private fun uriFor(f: File) = FileProvider.getUriForFile(this, "$packageName.files", f)

    private fun play(f: File) {
        if (isBusy(f)) {
            toast("Το αρχείο γράφεται αυτή τη στιγμή")
            return
        }
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uriFor(f), "video/mp4")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            toast("Δεν βρέθηκε εφαρμογή για βίντεο")
        }
    }

    private fun showOptions(f: File) {
        if (isBusy(f)) {
            toast("Το αρχείο γράφεται αυτή τη στιγμή")
            return
        }
        val locked = DashcamStorage.isLocked(this, f)
        val options = arrayOf(if (locked) "Ξεκλείδωμα" else "Κλείδωμα", "Κοινοποίηση", "Διαγραφή")
        AlertDialog.Builder(this)
            .setTitle(DashcamStorage.displayName(f))
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        val ok = if (locked) DashcamStorage.unlock(this, f) else DashcamStorage.lock(this, f)
                        if (!ok) toast("Αποτυχία")
                        reload()
                    }
                    1 -> share(f)
                    2 -> confirmDelete(f)
                }
            }
            .show()
    }

    private fun share(f: File) {
        val intent = Intent(Intent.ACTION_SEND)
            .setType("video/mp4")
            .putExtra(Intent.EXTRA_STREAM, uriFor(f))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(Intent.createChooser(intent, "Κοινοποίηση βίντεο"))
    }

    private fun confirmDelete(f: File) {
        AlertDialog.Builder(this)
            .setMessage("Διαγραφή της εγγραφής ${DashcamStorage.displayName(f)};")
            .setPositiveButton("Διαγραφή") { _, _ ->
                if (!f.delete()) toast("Αποτυχία διαγραφής")
                reload()
            }
            .setNegativeButton("Άκυρο", null)
            .show()
    }

    private inner class FileAdapter : BaseAdapter() {
        override fun getCount(): Int = files.size
        override fun getItem(position: Int): Any = files[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: layoutInflater.inflate(R.layout.item_recording, parent, false)
            val f = files[position]
            val locked = DashcamStorage.isLocked(this@RecordingsActivity, f)
            view.findViewById<ImageView>(R.id.rec_icon)
                .setImageResource(if (locked) R.drawable.ic_lock else R.drawable.ic_videocam)
            view.findViewById<TextView>(R.id.rec_title).text = DashcamStorage.displayName(f)
            view.findViewById<TextView>(R.id.rec_sub).text =
                if (isBusy(f)) "● Γράφεται τώρα" else formatSize(f.length())
            return view
        }
    }
}
