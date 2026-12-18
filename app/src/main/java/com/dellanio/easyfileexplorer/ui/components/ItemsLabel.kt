package com.dellanio.easyfileexplorer.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.dellanio.easyfileexplorer.R

/** "3 items", or "No items" for zero: Portuguese and French plural rules would otherwise give "0 item". */
@Composable
fun itemsLabel(n: Int): String =
    if (n == 0) stringResource(R.string.items_none) else pluralStringResource(R.plurals.items_count, n, n)
