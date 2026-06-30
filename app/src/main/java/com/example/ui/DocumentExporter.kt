package com.example.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.Attendance
import com.example.data.model.Payroll
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DocumentExporter {

    private fun getFormattedCurrentDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        return sdf.format(Date())
    }

    /**
     * Helper to draw text within a maximum width bounding box with truncation.
     */
    private fun drawCellText(canvas: Canvas, text: String, x: Float, y: Float, maxWidth: Float, paint: Paint, alignRight: Boolean = false) {
        var displayText = text
        val textWidth = paint.measureText(displayText)
        if (textWidth > maxWidth - 8f) {
            var length = displayText.length
            while (length > 0 && paint.measureText(displayText.substring(0, length) + "...") > maxWidth - 8f) {
                length--
            }
            displayText = if (length > 0) displayText.substring(0, length) + "..." else "..."
        }
        val drawX = if (alignRight) {
            x + maxWidth - paint.measureText(displayText) - 4f
        } else {
            x + 4f
        }
        canvas.drawText(displayText, drawX, y, paint)
    }

    /**
     * Export attendance logs to an Excel-compatible CSV file with Arabic UTF-8 BOM.
     */
    fun exportAttendanceToCsv(context: Context, attendanceList: List<Attendance>, isArabic: Boolean): Uri {
        val fileName = "Attendance_Report_${System.currentTimeMillis()}.csv"
        val file = File(context.cacheDir, fileName)
        val fos = FileOutputStream(file)
        
        // Write UTF-8 BOM so Excel opens Arabic correctly
        fos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
        
        val writer = OutputStreamWriter(fos, StandardCharsets.UTF_8)
        
        if (isArabic) {
            writer.write("الكود,اسم الموظف,التاريخ,وقت الحضور,وقت الانصراف,ساعات العمل,التأخير (دقائق),حالة الحضور\n")
            for (item in attendanceList) {
                val checkOutStr = item.checkOutTime ?: "مستمر بالعمل"
                val statusStr = when (item.status) {
                    "Present" -> "حاضر"
                    "Late" -> "متأخر"
                    "HalfDay" -> "نصف يوم"
                    "Absent" -> "غائب"
                    else -> item.status
                }
                writer.write("${item.employeeCode},${item.employeeNameAr},${item.date},${item.checkInTime},${checkOutStr},${item.workingHours},${item.lateMinutes},${statusStr}\n")
            }
        } else {
            writer.write("Employee Code,Employee Name,Date,Check In,Check Out,Worked Hours,Late Minutes,Status\n")
            for (item in attendanceList) {
                val checkOutStr = item.checkOutTime ?: "In Progress"
                writer.write("${item.employeeCode},${item.employeeNameEn},${item.date},${item.checkInTime},${checkOutStr},${item.workingHours},${item.lateMinutes},${item.status}\n")
            }
        }
        
        writer.flush()
        writer.close()
        fos.close()
        
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    /**
     * Export payroll records to an Excel-compatible CSV file with Arabic UTF-8 BOM.
     */
    fun exportPayrollToCsv(context: Context, payrollList: List<Payroll>, isArabic: Boolean): Uri {
        val fileName = "Payroll_Report_${System.currentTimeMillis()}.csv"
        val file = File(context.cacheDir, fileName)
        val fos = FileOutputStream(file)
        
        // Write UTF-8 BOM
        fos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
        
        val writer = OutputStreamWriter(fos, StandardCharsets.UTF_8)
        
        if (isArabic) {
            writer.write("الكود,اسم الموظف,القسم,الشهر,الراتب الأساسي,البدلات,المكافآت,الخصومات,الضرائب,صافي الراتب,حالة الصرف,تاريخ الصرف\n")
            for (item in payrollList) {
                val statusStr = if (item.status == "Paid") "تم الصرف" else "انتظار الصرف"
                writer.write("${item.employeeCode},${item.employeeNameAr},${item.departmentAr},${item.monthYear},${item.basicSalary},${item.allowances},${item.bonuses},${item.deductions},${item.taxes},${item.netSalary},${statusStr},${item.payDate ?: "-"}\n")
            }
        } else {
            writer.write("Code,Employee Name,Department,Month,Basic Salary,Allowances,Bonuses,Deductions,Taxes,Net Salary,Status,Payment Date\n")
            for (item in payrollList) {
                writer.write("${item.employeeCode},${item.employeeNameEn},${item.departmentEn},${item.monthYear},${item.basicSalary},${item.allowances},${item.bonuses},${item.deductions},${item.taxes},${item.netSalary},${item.status},${item.payDate ?: "-"}\n")
            }
        }
        
        writer.flush()
        writer.close()
        fos.close()
        
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    /**
     * Export attendance list to a multi-page PDF document.
     */
    fun exportAttendanceToPdf(context: Context, attendanceList: List<Attendance>, isArabic: Boolean): Uri {
        val document = PdfDocument()
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10f
            isAntiAlias = true
        }
        val headerPaint = Paint().apply {
            color = Color.WHITE
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(200, 220, 255)
            textSize = 10f
            isAntiAlias = true
        }
        val bgPaint = Paint().apply {
            color = Color.rgb(37, 99, 235) // primary blue
            isAntiAlias = true
        }
        val tableHeaderBgPaint = Paint().apply {
            color = Color.rgb(243, 244, 246) // light gray
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(229, 231, 235)
            strokeWidth = 1f
            isAntiAlias = true
        }

        // Layout boundaries
        val pageWidth = 595
        val pageHeight = 842
        val margin = 30f
        val tableWidth = pageWidth - (margin * 2)

        // Column layouts: Code (50), Employee (150), Date (80), CheckIn (75), CheckOut (75), Status (105)
        val colWidths = floatArrayOf(50f, 150f, 80f, 75f, 75f, 105f)
        val colHeadersAr = arrayOf("الكود", "اسم الموظف", "التاريخ", "حضور", "انصراف", "الحالة")
        val colHeadersEn = arrayOf("Code", "Employee Name", "Date", "In", "Out", "Status")

        var pageCount = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageCount).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        // Header Box
        canvas.drawRect(RectF(0f, 0f, pageWidth.toFloat(), 130f), bgPaint)
        
        // Draw Header Text
        val title = if (isArabic) "تقرير الحضور والانصراف الشهري" else "Monthly Attendance & Check-In Report"
        val subtitle = if (isArabic) "مجموعة نيكسورا الإدارية - Nexura HR Group" else "Nexura HR Group - Administrative Operations"
        canvas.drawText(title, margin, 45f, titlePaint)
        canvas.drawText(subtitle, margin, 65f, subtitlePaint)
        
        // Print date and stats on header
        val metaPaint = Paint().apply {
            color = Color.WHITE
            textSize = 9f
            isAntiAlias = true
        }
        val totalCountText = if (isArabic) "إجمالي السجلات: ${attendanceList.size}" else "Total Records: ${attendanceList.size}"
        val exportTimeText = if (isArabic) "تاريخ التصدير: ${getFormattedCurrentDate()}" else "Export Date: ${getFormattedCurrentDate()}"
        canvas.drawText(totalCountText, margin, 95f, metaPaint)
        canvas.drawText(exportTimeText, margin, 110f, metaPaint)

        // Draw Table Header
        var yPos = 160f
        canvas.drawRect(RectF(margin, yPos - 15f, margin + tableWidth, yPos + 10f), tableHeaderBgPaint)
        
        var xAccum = margin
        val headers = if (isArabic) colHeadersAr else colHeadersEn
        for (i in headers.indices) {
            val headerText = headers[i]
            val width = colWidths[i]
            val paintToUse = Paint(headerPaint).apply { color = Color.rgb(31, 41, 55) }
            drawCellText(canvas, headerText, xAccum, yPos - 1f, width, paintToUse, alignRight = isArabic && i == 1)
            xAccum += width
        }
        canvas.drawLine(margin, yPos + 10f, margin + tableWidth, yPos + 10f, linePaint)
        yPos += 25f

        // Draw Rows
        for (record in attendanceList) {
            // Check if we need to spawn a new page
            if (yPos > pageHeight - 60f) {
                // Footer page number before finishing
                val footerPaint = Paint().apply {
                    color = Color.GRAY
                    textSize = 9f
                    isAntiAlias = true
                }
                canvas.drawText("Page $pageCount", pageWidth / 2f - 15f, pageHeight - 25f, footerPaint)
                
                document.finishPage(page)
                
                pageCount++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageCount).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                
                // Subsequent page header
                yPos = 50f
                canvas.drawRect(RectF(margin, yPos - 15f, margin + tableWidth, yPos + 10f), tableHeaderBgPaint)
                xAccum = margin
                for (i in headers.indices) {
                    val headerText = headers[i]
                    val width = colWidths[i]
                    val paintToUse = Paint(headerPaint).apply { color = Color.rgb(31, 41, 55) }
                    drawCellText(canvas, headerText, xAccum, yPos - 1f, width, paintToUse, alignRight = isArabic && i == 1)
                    xAccum += width
                }
                canvas.drawLine(margin, yPos + 10f, margin + tableWidth, yPos + 10f, linePaint)
                yPos += 25f
            }

            // Draw current record row
            val empName = if (isArabic) record.employeeNameAr else record.employeeNameEn
            val checkOutStr = record.checkOutTime ?: (if (isArabic) "مستمر بالعمل" else "In Progress")
            val statusStr = when (record.status) {
                "Present" -> if (isArabic) "حاضر" else "Present"
                "Late" -> if (isArabic) "متأخر" else "Late"
                "HalfDay" -> if (isArabic) "نصف يوم" else "Half Day"
                "Absent" -> if (isArabic) "غائب" else "Absent"
                else -> record.status
            }

            val rowValues = arrayOf(
                record.employeeCode,
                empName,
                record.date,
                record.checkInTime,
                checkOutStr,
                statusStr
            )

            xAccum = margin
            for (i in rowValues.indices) {
                val valueText = rowValues[i]
                val width = colWidths[i]
                
                // Colorize status column for premium design aesthetics
                val cellPaint = Paint(textPaint)
                if (i == 5) {
                    cellPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    when (record.status) {
                        "Present" -> cellPaint.color = Color.rgb(16, 185, 129) // green
                        "Late" -> cellPaint.color = Color.rgb(245, 158, 11) // amber
                        "Absent" -> cellPaint.color = Color.rgb(239, 68, 68) // red
                    }
                }
                
                drawCellText(canvas, valueText, xAccum, yPos, width, cellPaint, alignRight = isArabic && i == 1)
                xAccum += width
            }

            // Draw line divider under row
            canvas.drawLine(margin, yPos + 6f, margin + tableWidth, yPos + 6f, linePaint)
            yPos += 20f
        }

        // Final footer
        val footerPaint = Paint().apply {
            color = Color.GRAY
            textSize = 9f
            isAntiAlias = true
        }
        canvas.drawText("Page $pageCount", pageWidth / 2f - 15f, pageHeight - 25f, footerPaint)
        
        document.finishPage(page)

        val pdfFile = File(context.cacheDir, "Attendance_Report_${System.currentTimeMillis()}.pdf")
        val out = FileOutputStream(pdfFile)
        document.writeTo(out)
        document.close()
        out.close()

        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
    }

    /**
     * Export payroll records to a multi-page PDF document.
     */
    fun exportPayrollToPdf(context: Context, payrollList: List<Payroll>, isArabic: Boolean): Uri {
        val document = PdfDocument()
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 9f
            isAntiAlias = true
        }
        val headerPaint = Paint().apply {
            color = Color.WHITE
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(200, 220, 255)
            textSize = 10f
            isAntiAlias = true
        }
        val bgPaint = Paint().apply {
            color = Color.rgb(16, 185, 129) // green theme for payroll
            isAntiAlias = true
        }
        val tableHeaderBgPaint = Paint().apply {
            color = Color.rgb(243, 244, 246) // light gray
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(229, 231, 235)
            strokeWidth = 1f
            isAntiAlias = true
        }

        // Layout boundaries
        val pageWidth = 595
        val pageHeight = 842
        val margin = 20f
        val tableWidth = pageWidth - (margin * 2)

        // Column layouts: Code (45), Employee (115), Dept (85), Month (60), Basic (60), Deduct (60), Net (70), Status (60)
        val colWidths = floatArrayOf(45f, 115f, 85f, 60f, 60f, 60f, 70f, 60f)
        val colHeadersAr = arrayOf("الكود", "اسم الموظف", "القسم", "الشهر", "الأساسي", "خصومات", "الصافي", "الحالة")
        val colHeadersEn = arrayOf("Code", "Employee", "Dept", "Month", "Basic", "Deduct", "Net", "Status")

        var pageCount = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageCount).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        // Header Box
        canvas.drawRect(RectF(0f, 0f, pageWidth.toFloat(), 130f), bgPaint)
        
        // Draw Header Text
        val title = if (isArabic) "مسير الرواتب الشهري المعتمد" else "Consolidated Monthly Payroll Report"
        val subtitle = if (isArabic) "إدارة الشؤون المالية والموارد البشرية - Nexura HR" else "Nexura HR Finance & Payroll Administration"
        canvas.drawText(title, margin, 45f, titlePaint)
        canvas.drawText(subtitle, margin, 65f, subtitlePaint)
        
        // Print date and stats on header
        val metaPaint = Paint().apply {
            color = Color.WHITE
            textSize = 9f
            isAntiAlias = true
        }
        val totalCountText = if (isArabic) 
            "إجمالي المسيرات: ${payrollList.size}   |   إجمالي الرواتب: ${payrollList.sumOf { it.netSalary }} SAR" 
            else "Total Payslips: ${payrollList.size}   |   Total Expenses: ${payrollList.sumOf { it.netSalary }} SAR"
        val exportTimeText = if (isArabic) "تاريخ استخراج المستند: ${getFormattedCurrentDate()}" else "Document Generated: ${getFormattedCurrentDate()}"
        canvas.drawText(totalCountText, margin, 95f, metaPaint)
        canvas.drawText(exportTimeText, margin, 110f, metaPaint)

        // Draw Table Header
        var yPos = 160f
        canvas.drawRect(RectF(margin, yPos - 15f, margin + tableWidth, yPos + 10f), tableHeaderBgPaint)
        
        var xAccum = margin
        val headers = if (isArabic) colHeadersAr else colHeadersEn
        for (i in headers.indices) {
            val headerText = headers[i]
            val width = colWidths[i]
            val paintToUse = Paint(headerPaint).apply { color = Color.rgb(31, 41, 55) }
            drawCellText(canvas, headerText, xAccum, yPos - 1f, width, paintToUse, alignRight = isArabic && i == 1)
            xAccum += width
        }
        canvas.drawLine(margin, yPos + 10f, margin + tableWidth, yPos + 10f, linePaint)
        yPos += 25f

        // Draw Rows
        for (record in payrollList) {
            // Check if we need to spawn a new page
            if (yPos > pageHeight - 60f) {
                // Footer page number before finishing
                val footerPaint = Paint().apply {
                    color = Color.GRAY
                    textSize = 9f
                    isAntiAlias = true
                }
                canvas.drawText("Page $pageCount", pageWidth / 2f - 15f, pageHeight - 25f, footerPaint)
                
                document.finishPage(page)
                
                pageCount++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageCount).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                
                // Subsequent page header
                yPos = 50f
                canvas.drawRect(RectF(margin, yPos - 15f, margin + tableWidth, yPos + 10f), tableHeaderBgPaint)
                xAccum = margin
                for (i in headers.indices) {
                    val headerText = headers[i]
                    val width = colWidths[i]
                    val paintToUse = Paint(headerPaint).apply { color = Color.rgb(31, 41, 55) }
                    drawCellText(canvas, headerText, xAccum, yPos - 1f, width, paintToUse, alignRight = isArabic && i == 1)
                    xAccum += width
                }
                canvas.drawLine(margin, yPos + 10f, margin + tableWidth, yPos + 10f, linePaint)
                yPos += 25f
            }

            // Draw current record row
            val empName = if (isArabic) record.employeeNameAr else record.employeeNameEn
            val deptName = if (isArabic) record.departmentAr else record.departmentEn
            val statusStr = if (record.status == "Paid") (if (isArabic) "تم الصرف" else "Paid") else (if (isArabic) "انتظار" else "Pending")

            val rowValues = arrayOf(
                record.employeeCode,
                empName,
                deptName,
                record.monthYear,
                "${record.basicSalary.toInt()}",
                "${record.deductions.toInt()}",
                "${record.netSalary.toInt()}",
                statusStr
            )

            xAccum = margin
            for (i in rowValues.indices) {
                val valueText = rowValues[i]
                val width = colWidths[i]
                
                // Colorize net salary and status columns
                val cellPaint = Paint(textPaint)
                if (i == 6) {
                    cellPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    cellPaint.color = Color.rgb(16, 185, 129) // Green for net salary
                } else if (i == 7) {
                    cellPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    if (record.status == "Paid") {
                        cellPaint.color = Color.rgb(16, 185, 129)
                    } else {
                        cellPaint.color = Color.rgb(245, 158, 11)
                    }
                }
                
                drawCellText(canvas, valueText, xAccum, yPos, width, cellPaint, alignRight = isArabic && i == 1)
                xAccum += width
            }

            // Draw line divider under row
            canvas.drawLine(margin, yPos + 6f, margin + tableWidth, yPos + 6f, linePaint)
            yPos += 20f
        }

        // Final footer
        val footerPaint = Paint().apply {
            color = Color.GRAY
            textSize = 9f
            isAntiAlias = true
        }
        canvas.drawText("Page $pageCount", pageWidth / 2f - 15f, pageHeight - 25f, footerPaint)
        
        document.finishPage(page)

        val pdfFile = File(context.cacheDir, "Payroll_Report_${System.currentTimeMillis()}.pdf")
        val out = FileOutputStream(pdfFile)
        document.writeTo(out)
        document.close()
        out.close()

        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
    }

    /**
     * Export a single employee detailed payslip to PDF.
     */
    fun exportSinglePayrollToPdf(context: Context, payroll: Payroll, isArabic: Boolean): Uri {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val bgPaint = Paint().apply {
            color = Color.rgb(16, 185, 129) // green header for payroll
            isAntiAlias = true
        }
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.rgb(107, 114, 128)
            textSize = 12f
            isAntiAlias = true
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        // Draw header background
        canvas.drawRect(RectF(0f, 0f, 595f, 120f), bgPaint)
        
        val headerTitle = if (isArabic) "كشف راتب موظف مفصل" else "Detailed Employee Payslip"
        canvas.drawText(headerTitle, 40f, 55f, titlePaint)
        
        val subText = if (isArabic) "مجموعة نيكسورا الإدارية - Nexura HR" else "Nexura HR Administrative Systems"
        val subtitlePaint = Paint().apply {
            color = Color.rgb(200, 255, 220)
            textSize = 11f
            isAntiAlias = true
        }
        canvas.drawText(subText, 40f, 80f, subtitlePaint)

        var y = 160f
        
        fun drawRow(label: String, value: String) {
            canvas.drawText(label, 40f, y, labelPaint)
            canvas.drawText(value, 300f, y, valuePaint)
            y += 30f
        }

        val name = if (isArabic) payroll.employeeNameAr else payroll.employeeNameEn
        val dept = if (isArabic) payroll.departmentAr else payroll.departmentEn
        
        drawRow(if (isArabic) "اسم الموظف:" else "Employee Name:", name)
        drawRow(if (isArabic) "الكود الوظيفي:" else "Employee Code:", payroll.employeeCode)
        drawRow(if (isArabic) "القسم:" else "Department:", dept)
        drawRow(if (isArabic) "الشهر والسنوات:" else "Month/Year:", payroll.monthYear)
        
        // Divider line
        canvas.drawLine(40f, y - 10f, 555f, y - 10f, Paint().apply { color = Color.LTGRAY; strokeWidth = 1f })
        y += 15f

        drawRow(if (isArabic) "الراتب الأساسي:" else "Basic Salary:", "+${payroll.basicSalary} SAR")
        drawRow(if (isArabic) "البدلات والمزايا:" else "Allowances & Perks:", "+${payroll.allowances} SAR")
        drawRow(if (isArabic) "المكافآت والزيادات:" else "Bonuses & Rewards:", "+${payroll.bonuses} SAR")
        
        val deductPaint = Paint(valuePaint).apply { color = Color.RED }
        canvas.drawText(if (isArabic) "الخصومات والغياب:" else "Deductions & Penalties:", 40f, y, labelPaint)
        canvas.drawText("-${payroll.deductions} SAR", 300f, y, deductPaint)
        y += 30f

        canvas.drawText(if (isArabic) "الضرائب والتأمينات:" else "Taxes & Insurances:", 40f, y, labelPaint)
        canvas.drawText("-${payroll.taxes} SAR", 300f, y, deductPaint)
        y += 35f

        // Net salary box
        val boxPaint = Paint().apply {
            color = Color.rgb(243, 244, 246)
            isAntiAlias = true
        }
        canvas.drawRect(RectF(40f, y - 20f, 555f, y + 25f), boxPaint)
        
        val netTitlePaint = Paint().apply {
            color = Color.rgb(16, 185, 129)
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText(if (isArabic) "صافي الراتب المستحق:" else "Net Salary Disbursed:", 50f, y + 10f, netTitlePaint)
        canvas.drawText("${payroll.netSalary} SAR", 300f, y + 10f, netTitlePaint)
        
        y += 70f
        
        drawRow(if (isArabic) "حالة الدفع الصرف:" else "Payment Status:", if (payroll.status == "Paid") (if (isArabic) "تم الصرف" else "Paid") else (if (isArabic) "معلق بانتظار الصرف" else "Pending Payment"))
        if (payroll.payDate != null) {
            drawRow(if (isArabic) "تاريخ الصرف والتحويل:" else "Payment Date:", payroll.payDate)
        }

        // Draw Footer
        val footerPaint = Paint().apply {
            color = Color.GRAY
            textSize = 9f
            isAntiAlias = true
        }
        canvas.drawText("Generated by Nexura HR System on ${getFormattedCurrentDate()}", 40f, 790f, footerPaint)

        document.finishPage(page)

        val file = File(context.cacheDir, "Payslip_${payroll.employeeCode}_${System.currentTimeMillis()}.pdf")
        val out = FileOutputStream(file)
        document.writeTo(out)
        document.close()
        out.close()

        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
