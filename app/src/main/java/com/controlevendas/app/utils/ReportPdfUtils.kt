package com.controlevendas.app.utils

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.core.content.FileProvider
import com.controlevendas.app.data.model.Venda
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale

object ReportPdfUtils {

    fun gerarPdfRelatorio(
        context: Context,
        mes: String,
        vendas: List<Venda>,
    ): File? {
        return try {
            val exportDir = File(context.cacheDir, "export")
            if (!exportDir.exists()) {
                exportDir.mkdirs()
            }

            val safeMesName = mes.replace("/", "_").replace(" ", "_")
            val file = File(exportDir, "Relatorio_Mensal_$safeMesName.pdf")

            val pdfDocument = PdfDocument()
            val titlePaint =
                Paint().apply {
                    isAntiAlias = true
                    textSize = 18f
                    isFakeBoldText = true
                    color = Color.BLACK
                }
            val subtitlePaint =
                Paint().apply {
                    isAntiAlias = true
                    textSize = 12f
                    color = Color.DKGRAY
                }
            val headerPaint =
                Paint().apply {
                    isAntiAlias = true
                    textSize = 11f
                    isFakeBoldText = true
                    color = Color.WHITE
                }
            val rowPaint =
                Paint().apply {
                    isAntiAlias = true
                    textSize = 10f
                    color = Color.BLACK
                }
            val linePaint =
                Paint().apply {
                    color = Color.LTGRAY
                    strokeWidth = 1f
                }
            val bgHeaderPaint =
                Paint().apply {
                    color = Color.rgb(100, 100, 100)
                }

            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4
            var page = pdfDocument.startPage(pageInfo)
            var canvas: Canvas = page.canvas

            var y = 40f
            val leftMargin = 40f
            val rightMargin = 555f

            canvas.drawText("RELATÓRIO MENSAL DE VENDAS", leftMargin, y, titlePaint)
            y += 22f
            canvas.drawText("Referência: $mes", leftMargin, y, subtitlePaint)
            y += 20f

            val totalItens = vendas.size
            val valorTotal = vendas.sumOf { v -> v.valorPeca }
            val formatador = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))

            canvas.drawText(
                "Total de Itens: $totalItens   |   Valor Total: ${formatador.format(valorTotal)}",
                leftMargin,
                y,
                subtitlePaint,
            )
            y += 30f

            // Cabeçalho da Tabela
            canvas.drawRect(leftMargin, y, rightMargin, y + 20f, bgHeaderPaint)
            y += 14f
            canvas.drawText("Cliente", leftMargin + 8f, y, headerPaint)
            canvas.drawText("Produto", leftMargin + 200f, y, headerPaint)
            canvas.drawText("Valor", rightMargin - 70f, y, headerPaint)
            y += 16f
            canvas.drawLine(leftMargin, y, rightMargin, y, linePaint)
            y += 15f

            for (v in vendas) {
                if (y > 780f) {
                    pdfDocument.finishPage(page)
                    page = pdfDocument.startPage(pageInfo)
                    canvas = page.canvas
                    y = 40f
                }

                val clienteText = if (v.cliente.length > 28) v.cliente.take(25) + "..." else v.cliente
                val produtoText = if (v.produto.length > 25) v.produto.take(22) + "..." else v.produto
                val valorText = formatador.format(v.valorPeca)

                canvas.drawText(clienteText, leftMargin + 8f, y, rowPaint)
                canvas.drawText(produtoText, leftMargin + 200f, y, rowPaint)
                canvas.drawText(valorText, rightMargin - 70f, y, rowPaint)

                y += 18f
                canvas.drawLine(leftMargin, y - 4f, rightMargin, y - 4f, linePaint)
                y += 4f
            }

            pdfDocument.finishPage(page)

            FileOutputStream(file).use { fos ->
                pdfDocument.writeTo(fos)
            }
            pdfDocument.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun compartilharPdf(
        context: Context,
        mes: String,
        vendas: List<Venda>,
    ) {
        val file = gerarPdfRelatorio(context, mes, vendas)
        if ((file != null) && file.exists()) {
            val contentUri =
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
            val intent =
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            val chooser = Intent.createChooser(intent, "Compartilhar Relatório PDF")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } else {
            Toast.makeText(context, "Erro ao gerar PDF", Toast.LENGTH_SHORT).show()
        }
    }

    fun imprimirRelatorio(
        context: Context,
        mes: String,
        vendas: List<Venda>,
    ) {
        val file = gerarPdfRelatorio(context, mes, vendas)
        if ((file != null) && file.exists()) {
            try {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
                val jobName = "Relatorio_Mensal_$mes"

                printManager.print(
                    jobName,
                    object : PrintDocumentAdapter() {
                        override fun onLayout(
                            oldAttributes: PrintAttributes?,
                            newAttributes: PrintAttributes?,
                            cancellationSignal: CancellationSignal?,
                            callback: LayoutResultCallback?,
                            extras: Bundle?,
                        ) {
                            if (cancellationSignal?.isCanceled == true) {
                                callback?.onLayoutCancelled()
                                return
                            }
                            val pInfo =
                                PrintDocumentInfo.Builder(jobName)
                                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                                    .build()
                            callback?.onLayoutFinished(pInfo, true)
                        }

                        override fun onWrite(
                            pages: Array<out PageRange>?,
                            destination: ParcelFileDescriptor?,
                            cancellationSignal: CancellationSignal?,
                            callback: WriteResultCallback?,
                        ) {
                            try {
                                FileInputStream(file).use { input ->
                                    ParcelFileDescriptor.AutoCloseOutputStream(destination).use { output ->
                                        input.copyTo(output)
                                    }
                                }
                                callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                            } catch (e: Exception) {
                                e.printStackTrace()
                                callback?.onWriteFailed(e.localizedMessage)
                            }
                        }
                    },
                    PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build(),
                )
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "Erro ao iniciar impressão", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Erro ao gerar documento para impressão", Toast.LENGTH_SHORT).show()
        }
    }
}
