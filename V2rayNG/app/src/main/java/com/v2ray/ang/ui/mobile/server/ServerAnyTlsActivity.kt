package com.v2ray.ang.ui.mobile.server

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.ui.mobile.compose.FormTextField
import com.v2ray.ang.ui.mobile.compose.SettingsSwitchItem

class ServerAnyTlsActivity : BaseServerActivity() {
    override val serverConfigType = EConfigType.ANYTLS

    @Composable
    override fun ScreenContent() {
        val state = rememberSaveable(saver = ServerUiState.Saver) {
            ServerUiState.from(initialConfig = initialConfig).apply { streamSecurity = AppConfig.TLS }
        }
        ServerEditorScaffold(title = stringResource(R.string.server_anytls), onSaveClick = {
            state.isPasswordError = state.password.isBlank()
            state.isPortError = state.port.toIntOrNull() !in 1..65535
            if (!state.isPasswordError && !state.isPortError) saveServer(state)
        }) {
            CommonBasicFields(state)
            FormTextField(stringResource(R.string.server_lab_id3), state.password,
                { state.password = it }, isError = state.isPasswordError)
            FormTextField(stringResource(R.string.server_lab_sni), state.sni, { state.sni = it })
            FormTextField(stringResource(R.string.server_lab_stream_alpn), state.alpn, { state.alpn = it })
            FormTextField(stringResource(R.string.server_lab_pinned_ca256), state.pinnedCA256,
                { state.pinnedCA256 = it })
            SettingsSwitchItem(
                title = stringResource(R.string.server_lab_allow_insecure),
                checked = state.allowInsecure,
                onCheckedChange = { state.allowInsecure = it }
            )
        }
    }
}
