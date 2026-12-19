package com.agendaacademica.datos

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.concurrent.ConcurrentHashMap

/**
 * Indica si el teléfono tiene internet, para avisar al estudiante cuando entra en modo avión.
 *
 * Firestore no depende de este aviso: guarda los cambios en su caché y los envía solo cuando vuelve
 * la conexión. El monitor solo sirve para que la interfaz lo explique.
 */
class MonitorConectividad(contexto: Context) {

    private val gestor = contexto.getSystemService(ConnectivityManager::class.java)

    fun estaConectadoAhora(): Boolean {
        val capacidades = gestor.getNetworkCapabilities(gestor.activeNetwork) ?: return false
        return capacidades.tieneInternet()
    }

    val conectado: Flow<Boolean> = callbackFlow {
        val redesConInternet = ConcurrentHashMap.newKeySet<Network>()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(red: Network, capacidades: NetworkCapabilities) {
                if (capacidades.tieneInternet()) redesConInternet.add(red) else redesConInternet.remove(red)
                trySend(redesConInternet.isNotEmpty())
            }

            override fun onLost(red: Network) {
                redesConInternet.remove(red)
                trySend(redesConInternet.isNotEmpty())
            }
        }
        trySend(estaConectadoAhora())
        val solicitud = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        gestor.registerNetworkCallback(solicitud, callback)
        awaitClose { gestor.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()

    private fun NetworkCapabilities.tieneInternet() =
        hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
