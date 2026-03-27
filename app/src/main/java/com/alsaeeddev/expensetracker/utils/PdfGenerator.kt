package com.alsaeeddev.expensetracker.utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.alsaeeddev.expensetracker.data.Expense
import com.alsaeeddev.expensetracker.ui.dashboard.FilterState
import java.io.OutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
/*

object PdfGenerator {

    fun generateExpensesPdf(
        context: Context,
        expenses: List<Expense>,
        totalIncome: Double,
        totalExpense: Double,
        totalBalance: Double,
        outputStream: OutputStream
    ) {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas
        val paint = Paint()

        var y = 40f

        // Title
        paint.textSize = 24f
        paint.isFakeBoldText = true
        canvas.drawText("Expense Report", 40f, y, paint)
        y += 40f

        // Date
        paint.textSize = 12f
        paint.isFakeBoldText = false
        val sdf = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault())
        canvas.drawText("Generated on: ${sdf.format(Date())}", 40f, y, paint)
        y += 30f

        // Summary Header
        paint.textSize = 16f
        paint.isFakeBoldText = true
        canvas.drawText("Financial Summary", 40f, y, paint)
        y += 25f

        // Summary Details
        paint.textSize = 14f
        paint.isFakeBoldText = false
        val format = NumberFormat.getCurrencyInstance(Locale.US)

        canvas.drawText("Total Income:", 40f, y, paint)
        paint.color = Color.parseColor("#2E7D32")
        canvas.drawText(format.format(totalIncome), 200f, y, paint)
        paint.color = Color.BLACK
        y += 20f

        canvas.drawText("Total Expense:", 40f, y, paint)
        paint.color = Color.parseColor("#C62828")
        canvas.drawText(format.format(totalExpense), 200f, y, paint)
        paint.color = Color.BLACK
        y += 20f

        paint.isFakeBoldText = true
        canvas.drawText("Current Balance:", 40f, y, paint)
        canvas.drawText(format.format(totalBalance), 200f, y, paint)
        y += 40f

        // Table Header
        paint.textSize = 14f
        paint.isFakeBoldText = true
        canvas.drawText("Date", 40f, y, paint)
        canvas.drawText("Description", 140f, y, paint)
        canvas.drawText("Category", 340f, y, paint)
        canvas.drawText("Amount", 480f, y, paint)
        y += 10f
        canvas.drawLine(40f, y, 555f, y, paint)
        y += 25f

        // Table Rows
        paint.isFakeBoldText = false
        val itemSdf = SimpleDateFormat("MMM dd", Locale.getDefault())

        for (expense in expenses) {
            if (y > 800) {
                pdfDocument.finishPage(page)
                // Note: Multi-page support would go here
                break
            }

            val isIncome = expense.category.lowercase() == "income"
            val amountText = (if (isIncome) "+" else "-") + format.format(expense.amount)

            canvas.drawText(itemSdf.format(Date(expense.timestamp)), 40f, y, paint)
            canvas.drawText(expense.description.take(25), 140f, y, paint)
            canvas.drawText(expense.category, 340f, y, paint)

            if (isIncome) paint.color = Color.parseColor("#2E7D32") else paint.color = Color.parseColor("#C62828")
            canvas.drawText(amountText, 480f, y, paint)
            paint.color = Color.BLACK

            y += 25f
        }

        pdfDocument.finishPage(page)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
    }
}
*/






object PdfGenerator {

    fun generateExpensesPdf(
        context: Context,
        expenses: List<Expense>,
        totalIncome: Double,
        totalExpense: Double,
        totalBalance: Double,
        outputStream: OutputStream,
        filterState: FilterState // <- new parameter
    ) {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas
        val paint = Paint()

        var y = 40f

        // Title
        paint.textSize = 24f
        paint.isFakeBoldText = true
        canvas.drawText("Expense Report", 40f, y, paint)
        y += 40f

        // Generated Date
        paint.textSize = 12f
        paint.isFakeBoldText = false
        val sdf = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault())
        canvas.drawText("Generated on: ${sdf.format(Date())}", 40f, y, paint)
        y += 20f

        // Time Period of Report
        val periodText = when (filterState) {
            is FilterState.All -> "Report Period: All"
            is FilterState.Monthly -> {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.MONTH, filterState.month)
                    set(Calendar.YEAR, filterState.year)
                }
                "Report Period: ${SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)}"
            }
            is FilterState.DateRange -> {
                val start = sdf.format(Date(filterState.startDate))
                val end = sdf.format(Date(filterState.endDate))
                "Report Period: $start - $end"
            }
        }
        canvas.drawText(periodText, 40f, y, paint)
        y += 30f

        // Summary Header
        paint.textSize = 16f
        paint.isFakeBoldText = true
        canvas.drawText("Financial Summary", 40f, y, paint)
        y += 25f

        // Summary Details
        paint.textSize = 14f
        paint.isFakeBoldText = false
        val format = NumberFormat.getCurrencyInstance(Locale.US)

        canvas.drawText("Total Income:", 40f, y, paint)
        paint.color = Color.parseColor("#2E7D32")
        canvas.drawText(format.format(totalIncome), 200f, y, paint)
        paint.color = Color.BLACK
        y += 20f

        canvas.drawText("Total Expense:", 40f, y, paint)
        paint.color = Color.parseColor("#C62828")
        canvas.drawText(format.format(totalExpense), 200f, y, paint)
        paint.color = Color.BLACK
        y += 20f

        paint.isFakeBoldText = true
        canvas.drawText("Current Balance:", 40f, y, paint)
        canvas.drawText(format.format(totalBalance), 200f, y, paint)
        y += 40f

        // Table Header
        paint.textSize = 14f
        paint.isFakeBoldText = true
        canvas.drawText("Date", 40f, y, paint)
        canvas.drawText("Description", 140f, y, paint)
        canvas.drawText("Category", 340f, y, paint)
        canvas.drawText("Amount", 480f, y, paint)
        y += 10f
        canvas.drawLine(40f, y, 555f, y, paint)
        y += 25f

        // Table Rows
        paint.isFakeBoldText = false
        val itemSdf = SimpleDateFormat("MMM dd", Locale.getDefault())

        for (expense in expenses) {
            if (y > 800) {
                pdfDocument.finishPage(page)
                // Note: Multi-page support would go here
                break
            }

            val isIncome = expense.category.lowercase() == "income"
            val amountText = (if (isIncome) "+" else "-") + format.format(expense.amount)

            canvas.drawText(itemSdf.format(Date(expense.timestamp)), 40f, y, paint)
            canvas.drawText(expense.description.take(25), 140f, y, paint)
            canvas.drawText(expense.category, 340f, y, paint)

            paint.color = if (isIncome) Color.parseColor("#2E7D32") else Color.parseColor("#C62828")
            canvas.drawText(amountText, 480f, y, paint)
            paint.color = Color.BLACK

            y += 25f
        }

        pdfDocument.finishPage(page)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
    }
}