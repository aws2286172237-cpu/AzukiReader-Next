package io.legado.app.ui.about

import android.os.Build
import android.os.Bundle
import android.view.View
import io.legado.app.BuildConfig
import io.legado.app.R
import io.legado.app.base.BaseBottomSheetDialogFragment
import io.legado.app.constant.AppConst
import io.legado.app.databinding.DialogUpdateBinding
import androidx.lifecycle.lifecycleScope
import io.legado.app.help.update.AppUpdate
import io.legado.app.help.update.AppVariant
import io.legado.app.help.update.InAppApkInstaller
import io.legado.app.help.update.InstallLaunchResult
import io.legado.app.model.Download
import kotlinx.coroutines.launch
import io.legado.app.utils.gone
import io.legado.app.utils.toastOnUi
import io.legado.app.utils.viewbindingdelegate.viewBinding
import io.noties.markwon.Markwon
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.html.HtmlPlugin
import io.noties.markwon.image.glide.GlideImagesPlugin

class UpdateDialog() : BaseBottomSheetDialogFragment(R.layout.dialog_update) {

    private val otherSettingsGateway get() = org.koin.core.context.GlobalContext.get().get<io.legado.app.domain.gateway.OtherSettingsGateway>()

    enum class Mode { UPDATE, VIEW_LOG }

    constructor(updateInfo: AppUpdate.UpdateInfo, mode: Mode = Mode.UPDATE) : this() {
        arguments = Bundle().apply {
            putString("newVersion", updateInfo.tagName)
            putString("updateBody", updateInfo.updateLog)
            putString("url", updateInfo.downloadUrl)
            putString("name", updateInfo.fileName)
            putString("mode", mode.name)
        }
    }

    private val checkVariant: AppVariant
        get() = when (otherSettingsGateway.currentSettings.updateToVariant) {
            "official_version" -> AppVariant.OFFICIAL
            "beta_release_version" -> AppVariant.BETA_RELEASE
            "all_version" -> AppVariant.ALL
            else -> AppConst.appInfo.appVariant
        }

    private val binding by viewBinding(DialogUpdateBinding::bind)

    private val mode: Mode
        get() = Mode.valueOf(arguments?.getString("mode") ?: Mode.UPDATE.name)

    override fun onFragmentCreated(view: View, savedInstanceState: Bundle?) {
        binding.tvCurrentVersion.text = BuildConfig.VERSION_NAME
        binding.tvVersion.text = arguments?.getString("newVersion")
        binding.tvAbi.text = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
        binding.tvVariable.text = checkVariant.toString()

        val updateBody = arguments?.getString("updateBody")
        if (updateBody.isNullOrBlank()) {
            toastOnUi(R.string.about_no_data)
            dismiss()
            return
        }

        binding.textView.post {
            Markwon.builder(requireContext())
                .usePlugin(GlideImagesPlugin.create(requireContext()))
                .usePlugin(HtmlPlugin.create())
                .usePlugin(TablePlugin.create(requireContext()))
                .build()
                .setMarkdown(binding.textView, updateBody)
        }

        when (mode) {
            Mode.UPDATE -> {
                val url = arguments?.getString("url")
                val fileName = arguments?.getString("name")
                binding.ivAward.gone()
                binding.tvUrl.text = url
                binding.btnUpdate.setOnClickListener {
                    if (url.isNullOrBlank() || fileName.isNullOrBlank()) {
                        toastOnUi(R.string.about_download_info_incomplete)
                        return@setOnClickListener
                    }
                    binding.btnUpdate.isEnabled = false
                    binding.btnUpdate.text = "正在下载…"
                    viewLifecycleOwner.lifecycleScope.launch {
                        runCatching {
                            InAppApkInstaller.downloadApk(
                                context = requireContext(),
                                url = url,
                                fileName = fileName,
                            ) { downloaded, total ->
                                val pct = if (total > 0L) "${(downloaded * 100L / total).toInt()}%" else InAppApkInstaller.formatSize(downloaded)
                                binding.btnUpdate.post {
                                    binding.btnUpdate.text = "下载中 $pct"
                                }
                            }
                        }.onSuccess { apkFile ->
                            binding.btnUpdate.isEnabled = true
                            binding.btnUpdate.text = "立即覆盖安装"
                            when (val res = InAppApkInstaller.installApk(requireContext(), apkFile)) {
                                InstallLaunchResult.Launched -> Unit
                                InstallLaunchResult.NeedUnknownSourcePermission ->
                                    toastOnUi("请允许安装未知应用后，返回点击「立即覆盖安装」")
                                is InstallLaunchResult.Failed -> toastOnUi(res.message)
                            }
                            binding.btnUpdate.setOnClickListener {
                                val r = InAppApkInstaller.installApk(requireContext(), apkFile)
                                if (r is InstallLaunchResult.Failed) toastOnUi(r.message)
                            }
                        }.onFailure { err ->
                            binding.btnUpdate.isEnabled = true
                            binding.btnUpdate.text = getString(R.string.about_update_action)
                            toastOnUi("下载失败：${err.localizedMessage ?: "未知错误"}")
                        }
                    }
                }
            }

            Mode.VIEW_LOG -> {
                binding.bottomSheetTitle.setText(R.string.about_installed_version_title)
                binding.tvVersion.text = BuildConfig.VERSION_NAME
                binding.btnUpdate.gone()
                binding.llCurrent.gone()
                binding.tvCurrentVersion.gone()
                binding.tvUrl.gone()
            }
        }
    }
}
