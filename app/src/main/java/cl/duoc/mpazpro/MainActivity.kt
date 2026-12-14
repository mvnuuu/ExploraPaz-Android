package cl.duoc.mpazpro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.mpazpro.navigation.AppNavigation
import cl.duoc.mpazpro.repository.MPAZRepository
import cl.duoc.mpazpro.repository.SessionRepository
import cl.duoc.mpazpro.ui.theme.ExploraPazTheme
import cl.duoc.mpazpro.viewmodel.AuthViewModel
import cl.duoc.mpazpro.viewmodel.MPAZViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val repository = remember { MPAZRepository(applicationContext) }
            val session = remember { SessionRepository(applicationContext) }
            val vm: MPAZViewModel = viewModel(factory = MPAZViewModel.factory(repository))
            val authVm: AuthViewModel = viewModel(factory = AuthViewModel.factory(session))
            ExploraPazTheme { AppNavigation(vm, authVm) }
        }
    }
}
