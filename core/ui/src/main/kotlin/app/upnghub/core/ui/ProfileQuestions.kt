package app.upnghub.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.model.Campus
import app.upnghub.core.model.StudentProfile
import app.upnghub.core.model.StudentType

/**
 * The two optional setup questions (proposal section 2.3), used on the welcome screen and in
 * Settings. Tapping a selected answer again clears it ("Not sure").
 */
@Composable
fun ProfileQuestions(
    profile: StudentProfile,
    onChange: (StudentProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Question(stringResource(R.string.profile_campus_question)) {
            Campus.entries.forEach { campus ->
                Choice(
                    label = stringResource(campus.label()),
                    selected = profile.campus == campus,
                    onClick = { onChange(profile.copy(campus = if (profile.campus == campus) null else campus)) },
                )
            }
        }
        Question(stringResource(R.string.profile_student_question)) {
            StudentType.entries.forEach { type ->
                Choice(
                    label = stringResource(type.label()),
                    selected = profile.studentType == type,
                    onClick = { onChange(profile.copy(studentType = if (profile.studentType == type) null else type)) },
                )
            }
        }
    }
}

@Composable
private fun Question(title: String, choices: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            choices()
        }
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = if (selected) {
            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.heightIn(max = FilterChipDefaults.IconSize)) }
        } else {
            null
        },
        modifier = Modifier.heightIn(min = 48.dp),
    )
}

fun Campus.label(): Int = when (this) {
    Campus.WAIGANI -> R.string.campus_waigani
    Campus.TAURAMA -> R.string.campus_taurama
    Campus.OPEN_COLLEGE -> R.string.campus_open_college
}

fun StudentType.label(): Int = when (this) {
    StudentType.NEW -> R.string.student_new
    StudentType.CONTINUING -> R.string.student_continuing
    StudentType.POSTGRADUATE -> R.string.student_postgraduate
}
