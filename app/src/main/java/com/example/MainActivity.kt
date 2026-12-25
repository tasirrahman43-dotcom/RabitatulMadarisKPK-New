val adminMadrasasState by vm.adminAllMadrasas.collectAsStateWithLifecycle()
val adminApplicationsState by vm.adminAllApplications.collectAsStateWithLifecycle()
val adminRegistrationsState by vm.adminAllRegistrations.collectAsStateWithLifecycle()
val localSubmissions by vm.localSubmissions.collectAsStateWithLifecycle()
val lastSubmittedReg by vm.lastSubmittedRegistration.collectAsStateWithLifecycle()

val approvedMadrasa = verifiedMadrasa?.takeIf { it.status == "approved" }
    ?: (myMadrasasState as? UiState.Success)?.data?.firstOrNull { it.status == "approved" }

val context = LocalContext.current
val mediaScope = rememberCoroutineScope()

var showStudentRegDialog by rememberSaveable { mutableStateOf(false) }
var initialRegCompetitionId by rememberSaveable { mutableStateOf<String?>(null) }
var studentPhotoUriStr by rememberSaveable { mutableStateOf("") }
var paymentReceiptUriStr by rememberSaveable { mutableStateOf("") }
var documentUriStr by rememberSaveable { mutableStateOf("") }
var documentName by rememberSaveable { mutableStateOf("") }
var isCopyingPhoto by remember { mutableStateOf(false) }
var isCopyingReceipt by remember { mutableStateOf(false) }
var isCopyingDocument by remember { mutableStateOf(false) }
var activeSlipReg by remember { mutableStateOf<CompetitionRegistration?>(null) }

val handlePickedImage: (Uri?, Boolean) -> Unit = { uri: Uri?, isStudentPhoto: Boolean ->
    if (uri == null) {
        vm.showMessage(strings.noImageSelectedMsg)
    } else {
        if (isStudentPhoto) isCopyingPhoto = true else isCopyingReceipt = true
        mediaScope.launch {
            val res = MediaCacheHelper.copyImageToCache(
                context = context,
                sourceUri = uri,
                prefix = if (isStudentPhoto) "student_photo" else "payment_receipt"
            )
            res.onSuccess { cached ->
                if (isStudentPhoto) {
                    if (studentPhotoUriStr.isNotBlank()) MediaCacheHelper.deleteIfCached(studentPhotoUriStr)
                    studentPhotoUriStr = cached.uri.toString()
                } else {
                    if (paymentReceiptUriStr.isNotBlank()) MediaCacheHelper.deleteIfCached(paymentReceiptUriStr)
                    paymentReceiptUriStr = cached.uri.toString()
                }
            }.onFailure { err ->
                vm.showMessage(err.localizedMessage ?: strings.imageCacheErrorMsg)
            }
            if (isStudentPhoto) isCopyingPhoto = false else isCopyingReceipt = false
        }
    }
}
