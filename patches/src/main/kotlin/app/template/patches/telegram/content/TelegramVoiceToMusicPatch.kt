package app.template.patches.telegram.content

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.TELEGRAM_COMPATIBILITY
import app.template.patches.shared.Constants.TELEGRAM_WEB_COMPATIBILITY
import app.template.patches.telegram.TelegramAndroidDocumentIsMusicFingerprint
import app.template.patches.telegram.TelegramWebDocumentIsMusicFingerprint
import app.template.patches.telegram.signature.telegramSpoofDependency

/**
 * Makes voice-note documents eligible for the music-player path without changing
 * Telegram's voice-message classification used by Raise-to-Listen/proximity logic.
 */
@Suppress("unused")
val telegramVoiceToMusicPatch = patch(
    name = "Voice to music",
    description = "Plays voice notes through the music-player path while preserving Raise-to-Listen.",
    default = true,
) {
    compatibleWith(TELEGRAM_COMPATIBILITY, TELEGRAM_WEB_COMPATIBILITY)
    dependsOn(telegramSpoofDependency())

    execute {
        val methods = listOf(
            TelegramAndroidDocumentIsMusicFingerprint.methodOrNull,
            TelegramWebDocumentIsMusicFingerprint.methodOrNull,
        ).filterNotNull().distinct()
        require(methods.size == 1) {
            "Expected exactly one Telegram 13.5.0 Document.isMusic(Document)Z classifier, found ${methods.size}"
        }
        val method = methods.single()
        requireNotNull(method.implementation) {
            "Telegram 13.5.0 Document.isMusic classifier has no implementation"
        }
        require(method.implementation!!.registerCount >= 6) {
            "Telegram 13.5.0 document classifier has insufficient scratch registers"
        }
        // Voice-note audio attributes take the music path. The stock classifier
        // remains the fall-through for every other document and MIME type.
        method.addInstructions(0, """
            if-eqz p0, :morphe_voice_music_original
            iget-object v0, p0, Lorg/telegram/tgnet/TLRPC${dollar}Document;->attributes:Ljava/util/ArrayList;
            if-eqz v0, :morphe_voice_music_original
            const/4 v1, 0x0
            :morphe_voice_music_loop
            invoke-virtual {v0}, Ljava/util/ArrayList;->size()I
            move-result v2
            if-ge v1, v2, :morphe_voice_music_original
            invoke-virtual {v0, v1}, Ljava/util/ArrayList;->get(I)Ljava/lang/Object;
            move-result-object v2
            instance-of v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}TL_documentAttributeAudio;
            if-eqz v3, :morphe_voice_music_next
            iget-boolean v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}Document;->attributes:Ljava/util/ArrayList;
            if-eqz v0, :morphe_voice_music_original
            const/4 v1, 0x0
            :morphe_voice_music_loop
            invoke-virtual {v0}, Ljava/util/ArrayList;->size()I
            move-result v2
            if-ge v1, v2, :morphe_voice_music_original
            invoke-virtual {v0, v1}, Ljava/util/ArrayList;->get(I)Ljava/lang/Object;
            move-result-object v2
            instance-of v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}TL_documentAttributeAudio;
            if-eqz v3, :morphe_voice_music_next
            iget-boolean v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}TL_documentAttributeAudio;
            if-eqz v3, :morphe_voice_music_next
            iget-boolean v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}Document;->attributes:Ljava/util/ArrayList;
            if-eqz v0, :morphe_voice_music_original
            const/4 v1, 0x0
            :morphe_voice_music_loop
            invoke-virtual {v0}, Ljava/util/ArrayList;->size()I
            move-result v2
            if-ge v1, v2, :morphe_voice_music_original
            invoke-virtual {v0, v1}, Ljava/util/ArrayList;->get(I)Ljava/lang/Object;
            move-result-object v2
            instance-of v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}TL_documentAttributeAudio;
            if-eqz v3, :morphe_voice_music_next
            iget-boolean v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}TL_documentAttributeAudio;
            if-eqz v3, :morphe_voice_music_next
            iget-boolean v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}Document;->attributes:Ljava/util/ArrayList;
            if-eqz v0, :morphe_voice_music_original
            const/4 v1, 0x0
            :morphe_voice_music_loop
            invoke-virtual {v0}, Ljava/util/ArrayList;->size()I
            move-result v2
            if-ge v1, v2, :morphe_voice_music_original
            invoke-virtual {v0, v1}, Ljava/util/ArrayList;->get(I)Ljava/lang/Object;
            move-result-object v2
            instance-of v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}TL_documentAttributeAudio;
            if-eqz v3, :morphe_voice_music_next
            iget-boolean v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}TL_documentAttributeAudio;
            if-eqz v3, :morphe_voice_music_next
            iget-boolean v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}Document;->attributes:Ljava/util/ArrayList;
            if-eqz v0, :morphe_voice_music_original
            const/4 v1, 0x0
            :morphe_voice_music_loop
            invoke-virtual {v0}, Ljava/util/ArrayList;->size()I
            move-result v2
            if-ge v1, v2, :morphe_voice_music_original
            invoke-virtual {v0, v1}, Ljava/util/ArrayList;->get(I)Ljava/lang/Object;
            move-result-object v2
            instance-of v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}TL_documentAttributeAudio;
            if-eqz v3, :morphe_voice_music_next
            iget-boolean v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}TL_documentAttributeAudio;
            if-eqz v3, :morphe_voice_music_next
            iget-boolean v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}Document;->attributes:Ljava/util/ArrayList;
            if-eqz v0, :morphe_voice_music_original
            const/4 v1, 0x0
            :morphe_voice_music_loop
            invoke-virtual {v0}, Ljava/util/ArrayList;->size()I
            move-result v2
            if-ge v1, v2, :morphe_voice_music_original
            invoke-virtual {v0, v1}, Ljava/util/ArrayList;->get(I)Ljava/lang/Object;
            move-result-object v2
            instance-of v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}TL_documentAttributeAudio;
            if-eqz v3, :morphe_voice_music_next
            iget-boolean v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}TL_documentAttributeAudio;
            if-eqz v3, :morphe_voice_music_next
            iget-boolean v3, v2, Lorg/telegram/tgnet/TLRPC${dollar}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
}DocumentAttribute;->voice:Z
            if-eqz v3, :morphe_voice_music_original
            const/4 v0, 0x1
            return v0
            :morphe_voice_music_next
            add-int/lit8 v1, v1, 0x1
            goto :morphe_voice_music_loop
            :morphe_voice_music_original
            nop
        """.trimIndent())
    }
}
