package com.controlevendas.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.controlevendas.app.ui.components.SeletorMesesBar
import com.controlevendas.app.ui.viewmodel.VendasViewModel
import com.controlevendas.app.utils.ExcelUtils
import com.controlevendas.app.utils.ReportPdfUtils
import java.text.NumberFormat
import java.util.Locale

@Composable
fun RelatorioMensalScreen(
    viewModel: VendasViewModel,
) {
    val vendas by viewModel.vendasFiltradas.collectAsState()
    val filtroMes by viewModel.filtroMes.collectAsState()
    val mesesDisponiveis by viewModel.mesesDisponiveis.collectAsState()

    val context = LocalContext.current
    val formatador = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))

    // Filtrar vendas do mês selecionado (excluindo placeholder de mês em branco)
    val vendasDoMes =
        remember(vendas, filtroMes) {
            vendas
                .asSequence()
                .filter { venda ->
                    val matchMes =
                        (filtroMes == null || filtroMes == "Todos" ||
                            venda.mesReferencia.equals(filtroMes, ignoreCase = true))
                    val isNotPlaceholder = !venda.cliente.contains("MÊS EM BRANCO", ignoreCase = true)
                    matchMes && isNotPlaceholder
                }
                .sortedBy { it.id }
                .toList()
        }

    val totalItens = vendasDoMes.size
    val valorTotal = vendasDoMes.sumOf { it.valorPeca }

    Column(modifier = Modifier.fillMaxSize()) {
        // Seletor de Mês
        SeletorMesesBar(
            meses = mesesDisponiveis,
            mesSelecionado = filtroMes,
            onSelectMes = { viewModel.setFiltroMes(it) },
        )

        // Barra de Ações para Exportar (Excel, PDF) e Imprimir
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Ações do Relatório",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // Exportar Excel
                IconButton(
                    onClick = {
                        if (vendasDoMes.isEmpty()) {
                            Toast.makeText(context, "Não há vendas para exportar neste mês.", Toast.LENGTH_SHORT).show()
                        } else {
                            ExcelUtils.abrirNoGooglePlanilhasOuCompartilhar(context, vendasDoMes)
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Default.FileDownload,
                        contentDescription = "Exportar Excel (.xlsx)",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                // Exportar PDF
                IconButton(
                    onClick = {
                        if (vendasDoMes.isEmpty()) {
                            Toast.makeText(context, "Não há vendas para exportar neste mês.", Toast.LENGTH_SHORT).show()
                        } else {
                            ReportPdfUtils.compartilharPdf(context, filtroMes ?: "Geral", vendasDoMes)
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = "Exportar PDF",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                // Imprimir
                IconButton(
                    onClick = {
                        if (vendasDoMes.isEmpty()) {
                            Toast.makeText(context, "Não há vendas para imprimir neste mês.", Toast.LENGTH_SHORT).show()
                        } else {
                            ReportPdfUtils.imprimirRelatorio(context, filtroMes ?: "Geral", vendasDoMes)
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Default.Print,
                        contentDescription = "Imprimir Relatório",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Cabeçalho com Resumo: Quantidade Total de Itens e Valor Total
        Card(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Total de Itens (Peças)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                    Text(
                        text = totalItens.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Valor Total",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                    Text(
                        text = formatador.format(valorTotal),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        // Listagem de Peças Vendidas
        if (vendasDoMes.isEmpty()) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Nenhuma venda registrada para este mês.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(vendasDoMes) { venda ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors =
                            CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = venda.produto,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Cliente: ${venda.cliente}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (venda.data.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Data: ${venda.data}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.outline,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = formatador.format(venda.valorPeca),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}
