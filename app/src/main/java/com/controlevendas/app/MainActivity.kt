package com.controlevendas.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.controlevendas.app.data.database.AppDatabase
import com.controlevendas.app.data.model.Venda
import com.controlevendas.app.data.repository.VendaRepository
import com.controlevendas.app.ui.screens.GerenciarClientesProdutosScreen
import com.controlevendas.app.ui.components.NovaVendaDialog
import com.controlevendas.app.ui.components.PagamentoDialog
import com.controlevendas.app.ui.screens.ClientesScreen
import com.controlevendas.app.ui.screens.DashboardScreen
import com.controlevendas.app.ui.screens.RelatorioMensalScreen
import com.controlevendas.app.ui.screens.VendasListScreen
import com.controlevendas.app.ui.theme.ControleVendasTheme
import com.controlevendas.app.ui.theme.TemaModo
import com.controlevendas.app.ui.viewmodel.VendasViewModel
import com.controlevendas.app.ui.viewmodel.VendasViewModelFactory
import com.controlevendas.app.utils.ExcelUtils

class MainActivity : ComponentActivity() {

    private val database by lazy { AppDatabase.getDatabase(this) }
    private val repository by lazy { VendaRepository(database.vendaDao()) }
    private val viewModel: VendasViewModel by viewModels {
        VendasViewModelFactory(repository)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val context = LocalContext.current
            val modoTema by viewModel.modoTema.collectAsState()

            var showSplash by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                delay(1500L)
                showSplash = false
                viewModel.inicializarTema(context)
                viewModel.verificarAtualizacao(context)
            }

            if (showSplash) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFFAF0E8)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.cris_logo),
                        contentDescription = "Logo Abertura",
                        modifier = Modifier.size(260.dp)
                    )
                }
            } else {
                ControleVendasTheme(modoTema = modoTema) {
                var abaSelecionada by remember { mutableIntStateOf(0) } // 0: Vendas, 1: Clientes, 2: Resumo
                val pagerState = rememberPagerState(initialPage = abaSelecionada, pageCount = { 4 })
                LaunchedEffect(pagerState.currentPage) {
                    abaSelecionada = pagerState.currentPage
                }
                LaunchedEffect(abaSelecionada) {
                    if (pagerState.currentPage != abaSelecionada) {
                        pagerState.animateScrollToPage(abaSelecionada)
                    }
                }
                var showNovaVendaDialog by remember { mutableStateOf(false) }
                var vendaEditando by remember { mutableStateOf<Venda?>(null) }
                var vendasParaEditarLote by remember { mutableStateOf<List<Venda>>(emptyList()) }
                var vendaParaPagamento by remember { mutableStateOf<Venda?>(null) }

                // Estados de Menu e Diálogos
                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val coroutineScope = rememberCoroutineScope()
                var showTemaDialog by remember { mutableStateOf(false) }
                var showGerenciarMesesDialog by remember { mutableStateOf(false) }
                var showCriarMesDialog by remember { mutableStateOf(false) }
                var mesParaEditar by remember { mutableStateOf<String?>(null) }
                var editarMesInput by remember { mutableStateOf("") }
                var mesParaExcluir by remember { mutableStateOf<String?>(null) }
                var mesParaExcluirSegundaEtapa by remember { mutableStateOf<String?>(null) }
var showBackupDialog by remember { mutableStateOf(false) }
var showConfirmRestaurarWarning by remember { mutableStateOf(false) }
var showPlanilhasDialog by remember { mutableStateOf(false) }
var showSobreDialog by remember { mutableStateOf(false) }

                var vendasImportadasDoArquivo by remember { mutableStateOf<List<Venda>>(emptyList()) }
                var showConfirmImportacaoArquivo by remember { mutableStateOf(false) }

                val novaVersao by viewModel.novaVersao.collectAsState()
                var ignorarAtualizacao by remember { mutableStateOf(false) }

                val clientesSugestoes by viewModel.clientesSugestoes.collectAsState()
                val produtosSugestoes by viewModel.produtosSugestoes.collectAsState()
                val filtroMes by viewModel.filtroMes.collectAsState()
                val todasVendas by viewModel.todasVendas.collectAsState()
                val mesesDisponiveis by viewModel.mesesDisponiveis.collectAsState()

                // Launchers de Arquivos (Storage Access Framework)
                val filePickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.GetContent()
                ) { uri ->
                    if (uri != null) {
                        val lidas = ExcelUtils.lerVendasDoUri(context, uri)
                        if (lidas.isNotEmpty()) {
                            vendasImportadasDoArquivo = lidas
                            showConfirmImportacaoArquivo = true
                        } else {
                            Toast.makeText(context, "Nenhuma venda válida encontrada no arquivo selecionado.", Toast.LENGTH_LONG).show()
                        }
                    }
                }

                val exportLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                ) { uri ->
                    if (uri != null) {
                        val ok = ExcelUtils.exportarVendasParaUri(context, todasVendas, uri)
                        if (ok) {
                            Toast.makeText(context, "Planilha Excel (.xlsx) salva com sucesso!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "Erro ao exportar planilha.", Toast.LENGTH_SHORT).show()
                        }
                    }
                }

                val restoreBackupLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.GetContent()
                ) { uri ->
                    if (uri != null) {
                        viewModel.restaurarBancoDeDados(context, uri)
                    }
                }

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                val titleText = when (abaSelecionada) {
                                    0 -> "VENDAS REALIZADAS"
                                    1 -> "RELATÓRIO MENSAL"
                                    2 -> "CLIENTES E PEÇAS"
                                    else -> "RESUMO FINANCEIRO"
                                }
                                Text(
                                    text = titleText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                            },
                            navigationIcon = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 4.dp, end = 4.dp)
                                ) {
                                    val isOpen = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open
                                    val rotation by animateFloatAsState(
                                        targetValue = if (isOpen) 90f else 0f,
                                        label = "menuRotation"
                                    )
                                    IconButton(onClick = {
                                        coroutineScope.launch {
                                            if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                        }
                                    }) {
                                        Icon(
                                            imageVector = if (isOpen) Icons.Default.Close else Icons.Default.Menu,
                                            contentDescription = if (isOpen) "Fechar menu" else "Abrir menu de opções",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.graphicsLayer(rotationZ = rotation)
                                        )
                                    }
                                    Image(
                                        painter = painterResource(id = R.drawable.cris_logo),
                                        contentDescription = "Logo Cris",
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 8.dp
                        ) {
                            NavigationBarItem(
                                selected = abaSelecionada == 0,
                                onClick = {
                                    coroutineScope.launch { pagerState.animateScrollToPage(0) }
                                },
                                icon = { Icon(Icons.Default.ReceiptLong, contentDescription = "Vendas") },
                                label = { Text("Vendas", fontWeight = if (abaSelecionada == 0) FontWeight.Bold else FontWeight.Normal) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = Color(0xFFFCE4EC)
                                )
                            )
                            NavigationBarItem(
                                selected = abaSelecionada == 1,
                                onClick = {
                                    coroutineScope.launch { pagerState.animateScrollToPage(1) }
                                },
                                icon = { Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = "Relatório Mensal") },
                                label = {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "Relatório",
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            fontWeight = if (abaSelecionada == 1) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            "Mensal",
                                            fontSize = 9.sp,
                                            maxLines = 1,
                                            fontWeight = if (abaSelecionada == 1) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = Color(0xFFFCE4EC)
                                )
                            )
                            NavigationBarItem(
                                selected = abaSelecionada == 2,
                                onClick = {
                                    coroutineScope.launch { pagerState.animateScrollToPage(2) }
                                },
                                icon = { Icon(Icons.Default.Group, contentDescription = "Clientes e Peças") },
                                label = {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "Clientes",
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            fontWeight = if (abaSelecionada == 2) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            "e Peças",
                                            fontSize = 9.sp,
                                            maxLines = 1,
                                            fontWeight = if (abaSelecionada == 2) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = Color(0xFFFCE4EC)
                                )
                            )
                            NavigationBarItem(
                                selected = abaSelecionada == 3,
                                onClick = {
                                    coroutineScope.launch { pagerState.animateScrollToPage(3) }
                                },
                                icon = { Icon(Icons.Default.BarChart, contentDescription = "Resumo") },
                                label = { Text("Resumo", fontWeight = if (abaSelecionada == 3) FontWeight.Bold else FontWeight.Normal) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = Color(0xFFFCE4EC)
                                )
                            )
                        }
                    },
                    floatingActionButton = {
                        FloatingActionButton(
                            onClick = {
                                vendaEditando = null
                                showNovaVendaDialog = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Nova Venda")
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        ModalNavigationDrawer(
                            drawerState = drawerState,
                            scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f),
                            drawerContent = {
                                val isDark = when (modoTema) {
                                    TemaModo.CLARO -> false
                                    TemaModo.ESCURO -> true
                                    TemaModo.SISTEMA -> isSystemInDarkTheme()
                                }
                                val drawerBg = if (isDark) MaterialTheme.colorScheme.surface else Color(0xFFFCE4EC)
                                val drawerContentColor = if (isDark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSecondaryContainer

                                ModalDrawerSheet(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(0.8f),
                                    drawerContainerColor = drawerBg,
                                    drawerShape = RectangleShape
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 20.dp),
                                            horizontalArrangement = Arrangement.Start,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.cris_logo),
                                                contentDescription = "Logo Cris",
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape),
                                                contentScale = ContentScale.Crop
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = "Menu de Opções",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = drawerContentColor
                                            )
                                        }
                                        HorizontalDivider(color = drawerContentColor.copy(alpha = 0.2f))
                                        NavigationDrawerItem(
                                            icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = drawerContentColor) },
                                            label = { Text("Gerenciar Meses", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = drawerContentColor) },
                                            selected = false,
                                            onClick = {
                                                coroutineScope.launch { drawerState.close() }
                                                showGerenciarMesesDialog = true
                                            },
                                            colors = NavigationDrawerItemDefaults.colors(
                                                unselectedContainerColor = Color.Transparent,
                                                unselectedTextColor = drawerContentColor,
                                                unselectedIconColor = drawerContentColor
                                            ),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                        HorizontalDivider(color = drawerContentColor.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 8.dp))
                                        NavigationDrawerItem(
                                            icon = { Icon(Icons.Default.TableChart, contentDescription = null, tint = drawerContentColor) },
                                            label = { Text("Planilhas", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = drawerContentColor) },
                                            selected = false,
                                            onClick = {
                                                coroutineScope.launch { drawerState.close() }
                                                showPlanilhasDialog = true
                                            },
                                            colors = NavigationDrawerItemDefaults.colors(
                                                unselectedContainerColor = Color.Transparent,
                                                unselectedTextColor = drawerContentColor,
                                                unselectedIconColor = drawerContentColor
                                            ),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        HorizontalDivider(color = drawerContentColor.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 8.dp))
                                        Surface(
                                            onClick = {
                                                val novoModo = if (modoTema == TemaModo.ESCURO) TemaModo.CLARO else TemaModo.ESCURO
                                                viewModel.setModoTema(context, novoModo)
                                            },
                                            color = Color.Transparent,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (modoTema == TemaModo.ESCURO) Icons.Default.NightsStay else Icons.Default.WbSunny,
                                                        contentDescription = null,
                                                        tint = drawerContentColor
                                                    )
                                                    Text(
                                                        text = if (modoTema == TemaModo.ESCURO) "Modo Escuro" else "Modo Claro",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = drawerContentColor
                                                    )
                                                }
                                                Switch(
                                                    checked = modoTema == TemaModo.ESCURO,
                                                    onCheckedChange = { checked ->
                                                        val novoModo = if (checked) TemaModo.ESCURO else TemaModo.CLARO
                                                        viewModel.setModoTema(context, novoModo)
                                                    }
                                                )
                                            }
                                        }
                                        NavigationDrawerItem(
                                            icon = { Icon(Icons.Default.Storage, contentDescription = null, tint = drawerContentColor) },
                                            label = { Text("Backup", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = drawerContentColor) },
                                            selected = false,
                                            onClick = {
                                                coroutineScope.launch { drawerState.close() }
                                                showBackupDialog = true
                                            },
                                            colors = NavigationDrawerItemDefaults.colors(
                                                unselectedContainerColor = Color.Transparent,
                                                unselectedTextColor = drawerContentColor,
                                                unselectedIconColor = drawerContentColor
                                            ),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                        NavigationDrawerItem(
                                            icon = { Icon(Icons.Default.History, contentDescription = null, tint = drawerContentColor) },
                                            label = { Text("Verificar atualizações", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = drawerContentColor) },
                                            selected = false,
                                            onClick = {
                                                coroutineScope.launch { drawerState.close() }
                                                viewModel.verificarAtualizacao(context, manual = true)
                                            },
                                            colors = NavigationDrawerItemDefaults.colors(
                                                unselectedContainerColor = Color.Transparent,
                                                unselectedTextColor = drawerContentColor,
                                                unselectedIconColor = drawerContentColor
                                            ),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                        NavigationDrawerItem(
                                            icon = { Icon(Icons.Default.Info, contentDescription = null, tint = drawerContentColor) },
                                            label = { Text("Sobre", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = drawerContentColor) },
                                            selected = false,
                                            onClick = {
                                                coroutineScope.launch { drawerState.close() }
                                                showSobreDialog = true
                                            },
                                            colors = NavigationDrawerItemDefaults.colors(
                                                unselectedContainerColor = Color.Transparent,
                                                unselectedTextColor = drawerContentColor,
                                                unselectedIconColor = drawerContentColor
                                            ),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                when (page) {
                                    0 -> ClientesScreen(
                                        viewModel = viewModel,
                                        onEditarVenda = { vendas ->
                                            vendasParaEditarLote = vendas
                                            vendaEditando = vendas.firstOrNull()
                                            showNovaVendaDialog = true
                                        },
                                        onExcluirVenda = { venda ->
                                            viewModel.excluirVenda(venda)
                                        }
                                    )
                                    1 -> RelatorioMensalScreen(viewModel = viewModel)
                                    2 -> GerenciarClientesProdutosScreen(viewModel = viewModel)
                                    3 -> DashboardScreen(viewModel = viewModel)
                                }
                            }
                        }
                    }

                    if (showNovaVendaDialog) {
                        NovaVendaDialog(
                            vendasParaEditar = vendasParaEditarLote,
                            mesAtual = if (filtroMes != null && filtroMes != "Todos") filtroMes!! else "",
                            sugestoesClientes = clientesSugestoes,
                            sugestoesProdutos = produtosSugestoes,
                            sugestoesMeses = mesesDisponiveis,
                            onDismiss = {
                                showNovaVendaDialog = false
                                vendasParaEditarLote = emptyList()
                                vendaEditando = null
                            },
                            onSalvar = { antigas, novas ->
                                if (antigas.isNotEmpty()) {
                                    val batchData = antigas.first().data
                                    val batchId = batchData.ifBlank { System.currentTimeMillis().toString() }
                                    val vendasComData = novas.map { it.copy(data = batchId) }
                                    viewModel.atualizarVendasLote(antigas, vendasComData)
                                } else {
                                    val batchId = System.currentTimeMillis().toString()
                                    novas.map { it.copy(data = batchId) }.forEach { viewModel.salvarVenda(it) }
                                }
                                showNovaVendaDialog = false
                                vendasParaEditarLote = emptyList()
                                vendaEditando = null
                            }
                        )
                    }

                    if (vendaParaPagamento != null) {
                        PagamentoDialog(
                            venda = vendaParaPagamento!!,
                            onDismiss = { vendaParaPagamento = null },
                            onConfirmarPagamento = { valor ->
                                viewModel.registrarPagamento(vendaParaPagamento!!, valor)
                                vendaParaPagamento = null
                            },
                            onQuitarTotal = {
                                viewModel.quitarVenda(vendaParaPagamento!!)
                                vendaParaPagamento = null
                            }
                        )
                    }

                    // Diálogo de Seleção de Tema
                    if (showTemaDialog) {
                        AlertDialog(
                            onDismissRequest = { showTemaDialog = false },
                            title = { Text("🎨 Selecionar Tema") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TemaModo.entries.forEach { modo ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    viewModel.setModoTema(context, modo)
                                                    showTemaDialog = false
                                                }
                                                .padding(vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = modoTema == modo,
                                                onClick = {
                                                    viewModel.setModoTema(context, modo)
                                                    showTemaDialog = false
                                                }
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = when (modo) {
                                                    TemaModo.SISTEMA -> "Padrão do Sistema"
                                                    TemaModo.CLARO -> "Modo Claro"
                                                    TemaModo.ESCURO -> "Modo Escuro"
                                                },
                                                fontSize = 16.sp
                                            )
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showTemaDialog = false }) {
                                    Text("Fechar")
                                }
                            }
                        )
                    }

                    // Diálogo de Gerenciar Meses
                    if (showGerenciarMesesDialog) {
                        AlertDialog(
                            onDismissRequest = { showGerenciarMesesDialog = false },
                            title = { Text("🗓️ Gerenciar Meses") },
                            text = {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { showCriarMesDialog = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 12.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Adicionar Novo Mês")
                                    }

                                    if (mesesDisponiveis.isEmpty()) {
                                        Text("Nenhum mês cadastrado no momento.", color = Color.Gray)
                                    } else {
                                        LazyColumn(
                                            modifier = Modifier.heightIn(max = 240.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            items(mesesDisponiveis) { mes ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(mes, fontWeight = FontWeight.Medium, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        IconButton(onClick = {
                                                            mesParaEditar = mes
                                                            editarMesInput = mes
                                                        }) {
                                                            Icon(
                                                                Icons.Default.Edit,
                                                                contentDescription = "Editar $mes",
                                                                tint = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                        IconButton(onClick = {
                                                            showGerenciarMesesDialog = false
                                                            mesParaExcluir = mes
                                                        }) {
                                                            Icon(
                                                                Icons.Default.DeleteOutline,
                                                                contentDescription = "Apagar $mes",
                                                                tint = MaterialTheme.colorScheme.error
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showGerenciarMesesDialog = false }) {
                                    Text("Fechar")
                                }
                            }
                        )
                    }

                    // Diálogo para Criar Mês em Branco (Calendário de Mês e Ano)
                    if (showCriarMesDialog) {
                        var selectedYearForCreation by remember { mutableIntStateOf(java.time.LocalDate.now().year) }
                        AlertDialog(
                            onDismissRequest = { showCriarMesDialog = false },
                            title = { Text("🗓️ Criar Mês em Branco") },
                            text = {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "Selecione o ano e o mês desejado:",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    // Seletor de Ano
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(onClick = { selectedYearForCreation-- }) {
                                            Icon(Icons.Default.ChevronLeft, contentDescription = "Ano anterior")
                                        }
                                        Text(
                                            text = selectedYearForCreation.toString(),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(onClick = { selectedYearForCreation++ }) {
                                            Icon(Icons.Default.ChevronRight, contentDescription = "Próximo ano")
                                        }
                                    }

                                    // Grade de Meses (3 colunas x 4 linhas)
                                    val mesesList = listOf(
                                        "JANEIRO", "FEVEREIRO", "MARÇO", "ABRIL",
                                        "MAIO", "JUNHO", "JULHO", "AGOSTO",
                                        "SETEMBRO", "OUTUBRO", "NOVEMBRO", "DEZEMBRO"
                                    )

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        for (row in mesesList.chunked(3)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                for (mes in row) {
                                                    val mesCompleto = "$mes/$selectedYearForCreation"
                                                    val jaExiste = mesesDisponiveis.contains(mesCompleto)

                                                    OutlinedButton(
                                                        onClick = {
                                                            if (jaExiste) {
                                                                Toast.makeText(context, "O mês $mesCompleto já está cadastrado!", Toast.LENGTH_SHORT).show()
                                                            } else {
                                                                viewModel.criarMesEmBranco(mesCompleto)
                                                                showCriarMesDialog = false
                                                                showGerenciarMesesDialog = false
                                                                Toast.makeText(context, "Mês em branco criado com sucesso!", Toast.LENGTH_SHORT).show()
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(44.dp),
                                                        colors = ButtonDefaults.outlinedButtonColors(
                                                            containerColor = if (jaExiste) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else Color.Transparent
                                                        ),
                                                        border = BorderStroke(
                                                            width = 1.dp,
                                                            color = if (jaExiste) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f) else MaterialTheme.colorScheme.primary
                                                        )
                                                    ) {
                                                        Text(
                                                            text = mes,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            color = if (jaExiste) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {},
                            dismissButton = {
                                TextButton(onClick = { showCriarMesDialog = false }) {
                                    Text("Cancelar")
                                }
                            }
                        )
                    }

                    // Diálogo para Editar/Renomear Mês
                    if (mesParaEditar != null) {
                        AlertDialog(
                            onDismissRequest = { mesParaEditar = null },
                            title = { Text("✏️ Renomear Mês") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Digite o novo nome do mês. Todas as vendas deste mês serão mantidas intactas:")
                                    OutlinedTextField(
                                        value = editarMesInput,
                                        onValueChange = { editarMesInput = it },
                                        singleLine = true,
                                        label = { Text("Mês/Ano") },
                                        placeholder = { Text("JANEIRO/2026") },
                                        supportingText = {
                                            if (editarMesInput.isNotBlank() && !editarMesInput.contains("/")) {
                                                Text("É obrigatório o uso da barra (/)", color = MaterialTheme.colorScheme.error)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        val novo = editarMesInput.trim().uppercase()
                                        val antigo = mesParaEditar!!
                                        if (novo.isNotBlank() && novo.contains("/")) {
                                            viewModel.renomearMes(antigo, novo)
                                            mesParaEditar = null
                                            Toast.makeText(context, "Mês renomeado com sucesso!", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    enabled = editarMesInput.isNotBlank() && editarMesInput.contains("/") && editarMesInput.trim().uppercase() != mesParaEditar?.uppercase()
                                ) {
                                    Text("Salvar")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { mesParaEditar = null }) {
                                    Text("Cancelar")
                                }
                            }
                        )
                    }

                    // Confirmação de Exclusão de Mês (Etapa 1)
                    if (mesParaExcluir != null) {
                        AlertDialog(
                            onDismissRequest = { mesParaExcluir = null },
                            title = { Text("⚠️ Atenção: Apagar Mês") },
                            text = {
                                Text("Você está prestes a apagar o mês \"$mesParaExcluir\" e todas as suas vendas associadas.\n\nDeseja realmente continuar?")
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        val m = mesParaExcluir!!
                                        mesParaExcluir = null
                                        mesParaExcluirSegundaEtapa = m
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text("Continuar", color = MaterialTheme.colorScheme.onError)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { mesParaExcluir = null }) {
                                    Text("Cancelar")
                                }
                            }
                        )
                    }

                    // Confirmação de Exclusão de Mês (Etapa 2 - Dupla Verificação)
                    if (mesParaExcluirSegundaEtapa != null) {
                        AlertDialog(
                            onDismissRequest = { mesParaExcluirSegundaEtapa = null },
                            title = { Text("⚠️ ATENÇÃO", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) },
                            text = {
                                Text(
                                    "⚠️ Tem certeza que deseja excluir? Todas as vendas serão apagadas",
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        viewModel.excluirMes(mesParaExcluirSegundaEtapa!!)
                                        mesParaExcluirSegundaEtapa = null
                                        Toast.makeText(context, "Mês apagado com sucesso!", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text("Sim, Apagar Definitivamente", color = MaterialTheme.colorScheme.onError)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { mesParaExcluirSegundaEtapa = null }) {
                                    Text("Cancelar")
                                }
                            }
                        )
                    }

                    // Diálogo de Gerenciamento de Planilhas
                    if (showPlanilhasDialog) {
                        AlertDialog(
                            onDismissRequest = { showPlanilhasDialog = false },
                            title = { Text("📊 Gerenciar Planilhas") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Escolha a operação de planilha desejada:")
                                    Button(
                                        onClick = {
                                            showPlanilhasDialog = false
                                            ExcelUtils.abrirNoGooglePlanilhasOuCompartilhar(context, todasVendas)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Exportar para Google Planilhas")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            showPlanilhasDialog = false
                                            exportLauncher.launch("Controle_de_Vendas.xlsx")
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Save, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Salvar Planilha (.xlsx)")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            showPlanilhasDialog = false
                                            filePickerLauncher.launch("*/*")
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Importar Planilha Existente")
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showPlanilhasDialog = false }) {
                                    Text("Fechar")
                                }
                            }
                        )
                    }

                    // Diálogo Sobre
                    if (showSobreDialog) {
                        val versaoApp = remember {
                            try {
                                val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                                val vName = pInfo.versionName ?: "1.7"
                                val vCode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                                    pInfo.longVersionCode
                                } else {
                                    @Suppress("DEPRECATION")
                                    pInfo.versionCode.toLong()
                                }
                                "$vName (Code $vCode)"
                            } catch (_: Exception) {
                                "1.7"
                            }
                        }

                        val dbSize = remember {
                            try {
                                val dbFile = context.getDatabasePath("controle_vendas.db")
                                if (dbFile.exists()) {
                                    val bytes = dbFile.length()
                                    val kb = bytes / 1024.0
                                    if (kb > 1024) {
                                        String.format(Locale.forLanguageTag("pt-BR"), "%.2f MB", kb / 1024.0)
                                    } else {
                                        String.format(Locale.forLanguageTag("pt-BR"), "%.2f KB", kb)
                                    }
                                } else {
                                    "0 KB"
                                }
                            } catch (_: Exception) {
                                "Desconhecido"
                            }
                        }

                        AlertDialog(
                            onDismissRequest = { showSobreDialog = false },
                            title = { Text("ℹ️ Sobre o Aplicativo") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Controle de Vendas Cris", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Text("• Versão: $versaoApp")
                                    Text("• Tamanho do Banco Local: $dbSize")
                                    Text("• Armazenamento: SQLite / Room Database")
                                    Text("• Repositório Git: GitHub (marcomkx/ControleVendasApp)")
                                    Text("• Tecnologias: Jetpack Compose, Material 3, Apache POI e Android Print API")
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Aplicativo desenvolvido para gerenciamento profissional de vendas, controle de pagamentos e relatórios mensais.", fontSize = 12.sp, color = Color.Gray)
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showSobreDialog = false }) {
                                    Text("Fechar")
                                }
                            }
                        )
                    }

                    // Diálogo de Gerenciamento de Backup
                    if (showBackupDialog) {
                        AlertDialog(
                            onDismissRequest = { showBackupDialog = false },
                            title = { Text("💾 Gerenciar Backup") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Escolha a operação de backup desejada:")
                                    Button(
                                        onClick = {
                                            showBackupDialog = false
                                            viewModel.exportarBancoParaDownloads(context)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Save, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Criar Backup (.db)")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            showBackupDialog = false
                                            showConfirmRestaurarWarning = true
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Restore, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Restaurar Backup (.db)", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showBackupDialog = false }) {
                                    Text("Fechar")
                                }
                            }
                        )
                    }

                    // Aviso de Substituição de Dados ao Restaurar Backup
                    if (showConfirmRestaurarWarning) {
                        AlertDialog(
                            onDismissRequest = { showConfirmRestaurarWarning = false },
                            title = { Text("⚠️ Atenção: Substituição de Dados") },
                            text = {
                                Text("A restauração de um arquivo de backup irá **substituir todos os dados atuais** do aplicativo pelos dados contidos no arquivo selecionado. Os dados atuais serão perdidos.\n\nDeseja continuar?")
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        showConfirmRestaurarWarning = false
                                        restoreBackupLauncher.launch("*/*")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text("Sim, Continuar", color = MaterialTheme.colorScheme.onError)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showConfirmRestaurarWarning = false }) {
                                    Text("Cancelar")
                                }
                            }
                        )
                    }

                    // Confirmação de Importação de Arquivo Selecionado
                    if (showConfirmImportacaoArquivo) {
                        AlertDialog(
                            onDismissRequest = { showConfirmImportacaoArquivo = false },
                            title = { Text("Importar Planilha") },
                            text = {
                                Text("Foram encontradas ${vendasImportadasDoArquivo.size} venda(s) no arquivo selecionado.\n\nDeseja importar e adicionar estas vendas ao aplicativo?")
                            },
                            confirmButton = {
                                Button(onClick = {
                                    vendasImportadasDoArquivo.forEach { v ->
                                        viewModel.salvarVenda(v)
                                    }
                                    showConfirmImportacaoArquivo = false
                                    Toast.makeText(context, "${vendasImportadasDoArquivo.size} vendas importadas com sucesso!", Toast.LENGTH_LONG).show()
                                }) {
                                    Text("Importar")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showConfirmImportacaoArquivo = false }) {
                                    Text("Cancelar")
                                }
                            }
                        )
                    }





                    // Notificação de Nova Versão no GitHub com Barra de Progresso In-App
                    var isDownloading by remember { mutableStateOf(false) }
                    var downloadProgress by remember { mutableFloatStateOf(0f) }
                    var downloadedBytes by remember { mutableLongStateOf(0L) }
                    var totalBytes by remember { mutableLongStateOf(0L) }

                    if (novaVersao != null && !ignorarAtualizacao && !isDownloading) {
                        AlertDialog(
                            onDismissRequest = { ignorarAtualizacao = true },
                            title = { Text("🚀 Nova Atualização Disponível!") },
                            text = {
                                Text("Uma nova versão (v${novaVersao!!.versionName}) do aplicativo está disponível no GitHub.\n\nDeseja baixar e atualizar agora?")
                            },
                            confirmButton = {
                                Button(onClick = {
                                    isDownloading = true
                                    coroutineScope.launch {
                                        val file = com.controlevendas.app.utils.UpdateChecker.downloadApkWithProgress(context, novaVersao!!) { prog, down, total ->
                                            downloadProgress = prog
                                            downloadedBytes = down
                                            totalBytes = total
                                        }
                                        isDownloading = false
                                        ignorarAtualizacao = true
                                        if (file != null && file.exists()) {
                                            com.controlevendas.app.utils.UpdateChecker.instalarApkPublic(context, file)
                                        } else {
                                            Toast.makeText(context, "Erro ao baixar atualização.", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }) {
                                    Text("Baixar e Instalar")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { ignorarAtualizacao = true }) {
                                    Text("Depois")
                                }
                            }
                        )
                    }

                    if (isDownloading) {
                        com.controlevendas.app.ui.components.UpdateProgressDialog(
                            versionName = novaVersao?.versionName ?: "",
                            progress = downloadProgress,
                            downloadedBytes = downloadedBytes,
                            totalBytes = totalBytes,
                            onCancel = {
                                isDownloading = false
                            }
                        )
                    }
                }
            }
          }
        }
    }
}
