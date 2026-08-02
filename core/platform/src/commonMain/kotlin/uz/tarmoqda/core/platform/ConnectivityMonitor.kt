package uz.tarmoqda.core.platform

import kotlinx.coroutines.flow.Flow

/**
 * Emits the device's network-reachability state, starting with the current value at the time of
 * collection. Used to retry legacy persisted mutation rows when the network comes back, rather
 * than waiting for the next app launch or a manually triggered compatibility sync.
 */
expect fun observeConnectivity(): Flow<Boolean>
