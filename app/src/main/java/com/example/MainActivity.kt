package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.campus.CampusDatabase
import com.example.data.campus.LiveLocationTracker
import com.example.data.campus.LocalCampusRepository
import com.example.data.local.PortalDatabase
import com.example.data.local.PortalPreferences
import com.example.data.repository.PortalRepository
import com.example.ui.CampusVoiceApp
import com.example.ui.viewmodel.CampusHubViewModel
import com.example.ui.viewmodel.PortalViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val preferences = PortalPreferences(applicationContext)
        val portalDatabase = PortalDatabase.getInstance(applicationContext)
        val portalRepository = PortalRepository(portalDatabase.portalDao())
        val aiRepository = PlaceholderAiRepository()

        val campusDatabase = CampusDatabase.getInstance(applicationContext)
        val campusRepository = LocalCampusRepository(campusDatabase.campusDao(), preferences)
        val locationTracker = LiveLocationTracker(applicationContext)

        setContent {
            val portalViewModel: PortalViewModel = viewModel(
                factory = PortalViewModel.factory(
                    repository = portalRepository,
                    preferences = preferences,
                    aiRepository = aiRepository
                )
            )
            val campusViewModel: CampusHubViewModel = viewModel(
                factory = CampusHubViewModel.factory(
                    repository = campusRepository,
                    locationTracker = locationTracker
                )
            )
            CampusVoiceApp(
                portalViewModel = portalViewModel,
                campusViewModel = campusViewModel
            )
        }
    }
}
