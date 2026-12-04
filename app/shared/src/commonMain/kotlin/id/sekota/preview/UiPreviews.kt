package id.sekota.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.sekota.app.AppState
import id.sekota.app.chrome.SiteFooter
import id.sekota.app.chrome.SiteHeader
import id.sekota.app.di.appModule
import id.sekota.core.designsystem.ButtonVariant
import id.sekota.core.designsystem.LocalReducedMotion
import id.sekota.core.designsystem.Overline
import id.sekota.core.designsystem.SekotaButton
import id.sekota.core.designsystem.SekotaChip
import id.sekota.core.designsystem.SekotaColors
import id.sekota.core.designsystem.SekotaTheme
import id.sekota.core.model.Language
import id.sekota.core.model.ProductSlug
import id.sekota.core.ui.ProvideWindowSize
import id.sekota.feature.books.presentation.BooksScreen
import id.sekota.feature.contact.presentation.ContactScreen
import id.sekota.feature.landing.presentation.LandingScreen
import id.sekota.feature.legal.domain.LegalDocType
import id.sekota.feature.legal.presentation.LegalScreen
import id.sekota.feature.product.presentation.ProductDetailScreen
import org.koin.compose.KoinApplicationPreview

/**
 * Compose previews for every screen, for the IDE preview panel (IntelliJ IDEA / Android
 * Studio with the Compose Multiplatform plugin).
 *
 * Each screen gets a desktop (1440x900) and a mobile (390x844) variant. Previews use a
 * scoped Koin context via [KoinApplicationPreview] and a fixed [AppState]; no global Koin
 * context, hash routing, or network call is involved. To preview English copy, change the
 * [PreviewHost] language argument to [Language.EN].
 */
@Composable
private fun PreviewHost(
    language: Language = Language.ID,
    content: @Composable (AppState) -> Unit,
) {
    KoinApplicationPreview(application = { modules(appModule) }) {
        SekotaTheme {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                ProvideWindowSize {
                    val state = remember(language) { AppState(initialLanguage = language) }
                    content(state)
                }
            }
        }
    }
}

@Preview(
    name = "Landing — desktop",
    group = "Screens",
    widthDp = 1440,
    heightDp = 900,
    showBackground = true,
)
@Preview(
    name = "Landing — mobile",
    group = "Screens",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
)
@Composable
fun LandingScreenPreview() {
    PreviewHost { appState ->
        LandingScreen(
            appState = appState,
            onProduct = {},
            onBook = {},
            onContact = {},
        )
    }
}

@Preview(
    name = "Clarivio — desktop",
    group = "Product",
    widthDp = 1440,
    heightDp = 900,
    showBackground = true,
)
@Preview(
    name = "Clarivio — mobile",
    group = "Product",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
)
@Composable
fun ProductClarivioPreview() = ProductPreview(ProductSlug.Clarivio)

@Preview(
    name = "Ascendio — desktop",
    group = "Product",
    widthDp = 1440,
    heightDp = 900,
    showBackground = true,
)
@Preview(
    name = "Ascendio — mobile",
    group = "Product",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
)
@Composable
fun ProductAscendioPreview() = ProductPreview(ProductSlug.Ascendio)

@Preview(
    name = "Sociara — desktop",
    group = "Product",
    widthDp = 1440,
    heightDp = 900,
    showBackground = true,
)
@Preview(
    name = "Sociara — mobile",
    group = "Product",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
)
@Composable
fun ProductSociaraPreview() = ProductPreview(ProductSlug.Sociara)

@Preview(
    name = "Evidara — desktop",
    group = "Product",
    widthDp = 1440,
    heightDp = 900,
    showBackground = true,
)
@Preview(
    name = "Evidara — mobile",
    group = "Product",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
)
@Composable
fun ProductEvidaraPreview() = ProductPreview(ProductSlug.Evidara)

@Composable
private fun ProductPreview(slug: ProductSlug) {
    PreviewHost { appState ->
        ProductDetailScreen(
            appState = appState,
            slug = slug,
            onProduct = {},
            onContact = {},
            onHomeSection = {},
        )
    }
}

@Preview(
    name = "Books — desktop",
    group = "Screens",
    widthDp = 1440,
    heightDp = 900,
    showBackground = true,
)
@Preview(
    name = "Books — mobile",
    group = "Screens",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
)
@Composable
fun BooksScreenPreview() {
    PreviewHost { appState ->
        BooksScreen(
            appState = appState,
            initialAnchor = null,
            onContact = {},
        )
    }
}

@Preview(
    name = "Contact — desktop",
    group = "Screens",
    widthDp = 1440,
    heightDp = 900,
    showBackground = true,
)
@Preview(
    name = "Contact — mobile",
    group = "Screens",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
)
@Composable
fun ContactScreenPreview() {
    PreviewHost { appState ->
        ContactScreen(appState = appState, initialPreset = null)
    }
}

@Preview(
    name = "Privacy — desktop",
    group = "Legal",
    widthDp = 1440,
    heightDp = 900,
    showBackground = true,
)
@Preview(
    name = "Privacy — mobile",
    group = "Legal",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
)
@Composable
fun PrivacyScreenPreview() {
    PreviewHost { appState ->
        LegalScreen(appState = appState, type = LegalDocType.Privacy)
    }
}

@Preview(
    name = "Terms — desktop",
    group = "Legal",
    widthDp = 1440,
    heightDp = 900,
    showBackground = true,
)
@Preview(
    name = "Terms — mobile",
    group = "Legal",
    widthDp = 390,
    heightDp = 844,
    showBackground = true,
)
@Composable
fun TermsScreenPreview() {
    PreviewHost { appState ->
        LegalScreen(appState = appState, type = LegalDocType.Terms)
    }
}

@Preview(
    name = "Header — desktop",
    group = "Chrome",
    widthDp = 1440,
    heightDp = 200,
    showBackground = true,
)
@Preview(
    name = "Header — mobile",
    group = "Chrome",
    widthDp = 390,
    heightDp = 200,
    showBackground = true,
)
@Composable
fun SiteHeaderPreview() {
    PreviewHost { appState ->
        SiteHeader(appState)
    }
}

@Preview(
    name = "Footer — desktop",
    group = "Chrome",
    widthDp = 1440,
    heightDp = 900,
    showBackground = true,
)
@Preview(
    name = "Footer — mobile",
    group = "Chrome",
    widthDp = 390,
    heightDp = 900,
    showBackground = true,
)
@Composable
fun SiteFooterPreview() {
    PreviewHost { appState ->
        SiteFooter(appState)
    }
}

@Preview(
    name = "Buttons, chips, overline",
    group = "Design system",
    widthDp = 800,
    heightDp = 420,
    showBackground = true,
)
@Composable
fun DesignSystemPreview() {
    PreviewHost {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Overline("Komponen")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SekotaButton(text = "Hubungi Kami", onClick = {})
                SekotaButton(
                    text = "Lihat Layanan",
                    onClick = {},
                    variant = ButtonVariant.Secondary,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SekotaChip(text = "Berbagi data")
                SekotaChip(text = "ID / EN", showDot = false)
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(SekotaColors.Line),
            ) {}
        }
    }
}
