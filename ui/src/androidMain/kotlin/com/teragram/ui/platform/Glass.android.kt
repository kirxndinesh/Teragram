package com.teragram.ui.platform

actual val canBlurBehind: Boolean = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
