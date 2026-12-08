package org.skepsun.kototoro.settings.about.changelog

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.jsoup.internal.StringUtil
import org.skepsun.kototoro.core.github.ReleaseNotesRepository
import org.skepsun.kototoro.core.ui.BaseViewModel
import javax.inject.Inject

@HiltViewModel
class ChangelogViewModel @Inject constructor(
    private val releaseNotesRepository: ReleaseNotesRepository,
) : BaseViewModel() {

    val changelog = MutableStateFlow<String?>(null)
    private var isLoaded = false

    fun loadIfNeeded() {
        if (isLoaded) return
        isLoaded = true
        launchLoadingJob(Dispatchers.Default) {
            val versions = releaseNotesRepository.getReleaseNotes()
            val stringJoiner = StringUtil.StringJoiner("\n\n\n")
            for (version in versions) {
                stringJoiner.add("# ")
                    .append(version.name)
                    .append("\n\n")
                    .append(version.notes)
            }
            changelog.value = stringJoiner.complete()
        }
    }
}
