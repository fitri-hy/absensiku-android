package com.fhylabs.attendance.util

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.fhylabs.attendance.data.Student
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.util.EnumMap
import java.util.Locale
import kotlin.math.max

object QrUtil {
    fun generateQr(text: String, size: Int = 512): Bitmap? {
        if (text.isBlank()) return null; return try {
            val h = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
                put(
                    EncodeHintType.MARGIN,
                    1
                ); put(EncodeHintType.CHARACTER_SET, "UTF-8")
            };
            val m = QRCodeWriter().encode(
                text,
                BarcodeFormat.QR_CODE,
                size,
                size,
                h
            ); Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565).also { b ->
                for (x in 0 until size) for (y in 0 until size) b.setPixel(
                    x,
                    y,
                    if (m[x, y]) Color.BLACK else Color.WHITE
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    fun generateStudentCard(s: Student, schoolName: String): Bitmap? {
        val qr = generateQr(s.nis, 330) ?: return null;
        val b = Bitmap.createBitmap(1016, 638, Bitmap.Config.ARGB_8888);
        val c = Canvas(b);
        val p = Paint(Paint.ANTI_ALIAS_FLAG); c.drawColor(Color.WHITE); p.color =
            Color.rgb(30, 64, 175); c.drawRect(0f, 0f, 1016f, 118f, p); fun t(
            v: String,
            x: Float,
            y: Float,
            z: Float,
            color: Int,
            bold: Boolean = false
        ) {
            p.color = color; p.textSize = z; p.typeface = Typeface.create(
                Typeface.DEFAULT,
                if (bold) Typeface.BOLD else Typeface.NORMAL
            ); c.drawText(v, x, y, p)
        }; t(
            schoolName.ifBlank { "Nama Sekolah" }.take(42),
            48f,
            58f,
            34f,
            Color.WHITE,
            true
        ); t("KARTU IDENTITAS SISWA • ABSENSI DIGITAL", 50f, 94f, 18f, Color.WHITE)
        val r = RectF(48f, 158f, 306f, 416f); p.color = Color.rgb(241, 245, 249); c.drawRoundRect(
            r,
            22f,
            22f,
            p
        ); s.photoData?.takeIf { it.isNotEmpty() }?.let(ImageUtil::byteArrayToBitmap)
            ?.let { photo ->
                val scale = max(r.width() / photo.width, r.height() / photo.height);
                val w = photo.width * scale;
                val h = photo.height * scale;
                val dst = RectF(
                    r.centerX() - w / 2,
                    r.centerY() - h / 2,
                    r.centerX() + w / 2,
                    r.centerY() + h / 2
                ); c.save(); c.clipPath(Path().apply {
                addRoundRect(
                    r,
                    22f,
                    22f,
                    Path.Direction.CW
                )
            }); c.drawBitmap(photo, null, dst, p); c.restore()
            }
        t(
            s.name.ifBlank { "-" },
            342f,
            194f,
            34f,
            Color.rgb(15, 23, 42),
            true
        ); t("NIS  ${s.nis.ifBlank { "-" }}", 342f, 238f, 24f, Color.rgb(71, 85, 105)); t(
            "JURUSAN",
            342f,
            294f,
            17f,
            Color.GRAY,
            true
        ); t(s.major.ifBlank { "-" }, 342f, 326f, 24f, Color.rgb(15, 23, 42)); t(
            "KELAS",
            342f,
            374f,
            17f,
            Color.GRAY,
            true
        ); t(s.className.ifBlank { "-" }, 342f, 406f, 24f, Color.rgb(15, 23, 42)); c.drawBitmap(
            qr,
            null,
            RectF(678f, 170f, 952f, 444f),
            p
        ); t("Pindai untuk absensi", 716f, 474f, 17f, Color.DKGRAY); p.color =
            Color.LTGRAY; c.drawRect(
            48f,
            510f,
            968f,
            512f,
            p
        ); t(
            "Kartu ini hanya berlaku untuk pemilik yang namanya tercantum.",
            48f,
            558f,
            18f,
            Color.DKGRAY
        ); t("ID: ${s.id.take(8).uppercase(Locale.ROOT)}", 48f, 594f, 16f, Color.GRAY); return b
    }

    fun saveBitmapToGallery(c: Context, b: Bitmap, n: String): Uri? {
        val v = ContentValues().apply {
            put(
                MediaStore.MediaColumns.DISPLAY_NAME,
                "$n.png"
            ); put(
            MediaStore.MediaColumns.MIME_TYPE,
            "image/png"
        ); if (Build.VERSION.SDK_INT >= 29) put(
            MediaStore.MediaColumns.RELATIVE_PATH,
            "Pictures/AttendanceQR"
        )
        };
        val u = c.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v)
            ?: return null; return try {
            c.contentResolver.openOutputStream(u)
                .use { b.compress(Bitmap.CompressFormat.PNG, 100, it!!) }; u
        } catch (_: Exception) {
            c.contentResolver.delete(u, null, null); null
        }
    }
}
