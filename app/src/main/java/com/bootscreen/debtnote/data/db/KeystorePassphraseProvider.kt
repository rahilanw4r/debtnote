package com.bootscreen.debtnote.data.db
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

/** SQLCipher passphrase wrapped with AES-GCM; AES key is held by Android Keystore. */
class KeystorePassphraseProvider(context:Context) {
 private val prefs=context.getSharedPreferences("database_key",Context.MODE_PRIVATE)
 fun getPassphrase():ByteArray {
  val alias="debtnote_database_key"
  val store=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
  val key=store.getKey(alias,null) as? javax.crypto.SecretKey ?: createKey(alias)
  val wrapped=prefs.getString("wrapped_passphrase",null)
  if(wrapped!=null) {
   val parts=wrapped.split(":")
   require(parts.size==2) { "Invalid encrypted database key material" }
   val cipher=Cipher.getInstance("AES/GCM/NoPadding")
   cipher.init(Cipher.DECRYPT_MODE,key,GCMParameterSpec(128,Base64.decode(parts[0],Base64.NO_WRAP)))
   return cipher.doFinal(Base64.decode(parts[1],Base64.NO_WRAP))
  }
  val passphrase=ByteArray(32).also(java.security.SecureRandom()::nextBytes)
  val cipher=Cipher.getInstance("AES/GCM/NoPadding")
  cipher.init(Cipher.ENCRYPT_MODE,key)
  val wrappedValue=Base64.encodeToString(cipher.iv,Base64.NO_WRAP)+":"+
   Base64.encodeToString(cipher.doFinal(passphrase),Base64.NO_WRAP)
  check(prefs.edit().putString("wrapped_passphrase",wrappedValue).commit())
  return passphrase
 }
 private fun createKey(alias:String):javax.crypto.SecretKey {
  val generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore")
  generator.init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
   .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
   .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
   .setRandomizedEncryptionRequired(true).build())
  return generator.generateKey()
 }
}
