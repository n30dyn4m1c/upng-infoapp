package app.upnghub.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.HubPreferences
import app.upnghub.core.designsystem.BrandMark
import app.upnghub.core.designsystem.MetaText
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.model.Campus
import app.upnghub.core.model.StudentProfile
import app.upnghub.core.model.StudentType
import app.upnghub.core.ui.ProfileQuestions
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WelcomeViewModel @Inject constructor(private val preferences: HubPreferences) : ViewModel() {
    fun finish(profile: StudentProfile, onDone: () -> Unit) {
        viewModelScope.launch {
            preferences.saveProfile(profile)
            onDone()
        }
    }
}

/**
 * First launch: the university's mark and motto, then two optional questions. Everything can
 * be skipped, and answers stay on the phone.
 */
@Composable
fun WelcomeScreen(onDone: () -> Unit, viewModel: WelcomeViewModel = hiltViewModel()) {
    var campus by rememberSaveable { mutableStateOf<String?>(null) }
    var student by rememberSaveable { mutableStateOf<String?>(null) }
    val profile = StudentProfile(Campus.fromId(campus), StudentType.fromId(student))
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            Spacer(Modifier.heightIn(min = Spacing.l))
            BrandMark(showMotto = true, centered = true, crestSize = 96.dp, modifier = Modifier.fillMaxWidth())
            Text(
                stringResource(R.string.welcome_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Text(stringResource(R.string.welcome_body), style = MaterialTheme.typography.bodyLarge)
            ProfileQuestions(profile, onChange = {
                campus = it.campus?.id
                student = it.studentType?.id
            })
            MetaText(stringResource(R.string.welcome_privacy))
            Button(
                onClick = { viewModel.finish(profile, onDone) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) {
                Text(stringResource(R.string.welcome_continue))
            }
            TextButton(
                onClick = { viewModel.finish(StudentProfile(), onDone) },
                modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.welcome_skip))
            }
        }
    }
}
