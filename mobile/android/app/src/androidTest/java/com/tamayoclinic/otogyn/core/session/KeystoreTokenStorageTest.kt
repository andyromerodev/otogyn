package com.tamayoclinic.otogyn.core.session

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeystoreTokenStorageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "token_storage_test"
    private val preferences = context.getSharedPreferences(name, Context.MODE_PRIVATE)
    private val storage = KeystoreTokenStorage(context, name)

    @Before
    fun setUp() {
        preferences.edit().clear().commit()
    }

    @After
    fun tearDown() {
        preferences.edit().clear().commit()
    }

    @Test
    fun read_withoutToken_returnsNull() {
        assertNull(storage.read())
    }

    @Test
    fun save_thenRead_returnsToken_fromNewInstance() {
        storage.save("fake.token+/=")

        assertEquals("fake.token+/=", KeystoreTokenStorage(context, name).read())
    }

    @Test
    fun save_replacesToken() {
        storage.save("first")
        storage.save("second")

        assertEquals("second", storage.read())
    }

    @Test
    fun clear_deletesToken() {
        storage.save("fake-token")

        storage.clear()

        assertNull(storage.read())
        assertEquals(emptyMap<String, Any>(), preferences.all)
    }

    @Test
    fun save_doesNotStorePlainText() {
        storage.save("fake-token")

        assertFalse(preferences.all.values.any { it.toString().contains("fake-token") })
    }

    @Test
    fun read_whenValueCannotBeDecrypted_deletesItAndReturnsNull() {
        storage.save("fake-token")
        val key = preferences.all.keys.single()
        listOf("not-encrypted", "AAAA:BBBB", "%%:%%").forEach { corrupt ->
            preferences.edit().putString(key, corrupt).commit()

            assertNull(corrupt, storage.read())
            assertEquals(corrupt, emptyMap<String, Any>(), preferences.all)
        }
    }
}
