package com.vibecodingjapan.llrassistant.data.firebase

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = Firebase.auth,
    private val db: FirebaseFirestore = Firebase.firestore
) {

    val currentUser: FirebaseUser?
        get() = auth.currentUser

    fun observeAuthUser(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose {
            auth.removeAuthStateListener(listener)
        }
    }

    suspend fun signInWithEmail(email: String, password: String): FirebaseUser {
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: error("登录失败，未获取到用户信息")
        ensureUserProfile(user)
        return user
    }

    suspend fun sendPasswordResetEmail(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    suspend fun ensureUserProfile(user: FirebaseUser) {
        val docRef = db.collection("users").document(user.uid)
        val snapshot = docRef.get().await()
        val resolvedName = (user.displayName ?: user.email?.substringBefore("@") ?: "语言学习者")
            .trim()
            .ifEmpty { "语言学习者" }
            .take(60)
        val resolvedEmail = (user.email ?: "").take(254)

        if (!snapshot.exists()) {
            val data = hashMapOf(
                "uid" to user.uid,
                "email" to resolvedEmail,
                "displayName" to resolvedName,
                "isAnonymous" to user.isAnonymous,
                "totalSessions" to 0,
                "totalVocabWords" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(data).await()
        } else {
            val updates = hashMapOf<String, Any>(
                "email" to resolvedEmail,
                "displayName" to resolvedName,
                "isAnonymous" to user.isAnonymous,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
        }
    }

    fun signOut() {
        auth.signOut()
    }
}
