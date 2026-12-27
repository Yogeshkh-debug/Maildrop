package com.example.domain

object HtmlSanitizer {

    data class SanitizedResult(
        val htmlDocument: String,
        val blockedItemsCount: Int,
        val remoteImagesCount: Int
    )

    private val scriptRegex = Regex("""(?is)<script[^>]*>.*?</script>|<script[^>]*/>""")
    private val iframeRegex = Regex("""(?is)<iframe[^>]*>.*?</iframe>|<iframe[^>]*/>""")
    private val objectEmbedRegex = Regex(
        """(?is)<(object|embed|applet|meta|svg|math|form|base)[^>]*>.*?</\1>|<(object|embed|applet|meta|svg|math|form|input|button|textarea|select|base|link)[^>]*>"""
    )
    private val styleBlockRegex = Regex("""(?is)<style[^>]*>.*?</style>""")
    private val styleDangerousCssRegex = Regex("""(?i)(@import|expression\s*\(|url\(\s*['"]?\s*(?:javascript:|vbscript:|data:|file:|https?://)[^)]*\))""")
    private val eventHandlerRegex = Regex("""(?i)\s+on[a-z]+\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)""")
    private val srcdocAttrRegex = Regex("""(?i)\s+srcdoc\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)""")
    private val dangerousUrlRegex = Regex(
        """(?i)\b(href|src|action|formaction|xlink:href)\s*=\s*(?:"\s*(?:javascript|vbscript|file|intent|data\s*:\s*text/html):[^"]*"|'\s*(?:javascript|vbscript|file|intent|data\s*:\s*text/html):[^']*'|(?!(?:"|'))(?:javascript|vbscript|file|intent):[^\s>]+)"""
    )
    private val trackingPixelRegex = Regex(
        """(?is)<img[^>]*(?:width\s*=\s*["']?1["']?|height\s*=\s*["']?1["']?|display\s*:\s*none|visibility\s*:\s*hidden)[^>]*>"""
    )
    private val remoteImgSrcRegex = Regex("""(?is)<img([^>]*)\ssrc\s*=\s*(?:"https?://[^"]*"|'https?://[^']*')([^>]*)>""")
    private val cssRemoteUrlRegex = Regex("""(?i)url\(\s*['"]?https?://[^)]+\)""")

    fun sanitize(
        rawHtml: String,
        blockRemoteImages: Boolean,
        isDarkMode: Boolean
    ): SanitizedResult {
        var working = rawHtml
        var blockedCount = 0
        val remoteImgCount = remoteImgSrcRegex.findAll(rawHtml).count() +
            trackingPixelRegex.findAll(rawHtml).count()

        // Always strip executable scripts, iframes, SVGs/forms/links, inline handlers, srcdoc, and dangerous URI schemes
        working = scriptRegex.replace(working) { blockedCount++; "" }
        working = iframeRegex.replace(working) { blockedCount++; "" }
        working = objectEmbedRegex.replace(working) { blockedCount++; "" }
        working = eventHandlerRegex.replace(working) { blockedCount++; "" }
        working = srcdocAttrRegex.replace(working) { blockedCount++; "" }
        working = dangerousUrlRegex.replace(working) { match ->
            blockedCount++
            val attr = match.groupValues.getOrNull(1)?.lowercase()?.takeIf { it == "href" || it == "src" } ?: "href"
            "$attr=\"#\""
        }
        working = styleBlockRegex.replace(working) { match ->
            val block = match.value
            if (styleDangerousCssRegex.containsMatchIn(block)) {
                blockedCount++
                styleDangerousCssRegex.replace(block, "none")
            } else {
                block
            }
        }

        // Always strip 1x1 hidden tracking pixels even when user chooses to load visible images
        working = trackingPixelRegex.replace(working) { blockedCount++; "" }

        if (blockRemoteImages) {
            working = remoteImgSrcRegex.replace(working) { _ ->
                blockedCount++
                "<span style=\"display:inline-block;padding:4px 8px;border-radius:8px;" +
                    "font-size:12px;opacity:0.75;border:1px dashed currentColor;\">Blocked remote image</span>"
            }
            working = cssRemoteUrlRegex.replace(working) { blockedCount++; "none" }
        }

        val cspImgDirective = if (blockRemoteImages) "'none'" else "https: data:"
        val bg = if (isDarkMode) "#1C1C1E" else "#FFFFFF"
        val fg = if (isDarkMode) "#F2F2F7" else "#1C1C1E"
        val link = if (isDarkMode) "#0A84FF" else "#007AFF"
        val mutedBorder = if (isDarkMode) "#38383A" else "#E5E5EA"

        val wrapped = """
            <!DOCTYPE html>
            <html>
            <head>
              <meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'; img-src $cspImgDirective; form-action 'none'; base-uri 'none';" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=2.0" />
              <style>
                * { box-sizing: border-box; max-width: 100% !important; }
                body {
                  margin: 0;
                  padding: 16px;
                  background-color: $bg;
                  color: $fg;
                  font-family: -apple-system, BlinkMacSystemFont, 'Inter', Roboto, sans-serif;
                  font-size: 15px;
                  line-height: 1.55;
                  word-wrap: break-word;
                }
                a { color: $link; text-decoration: none; }
                img { max-width: 100% !important; height: auto !important; border-radius: 8px; }
                table { width: 100% !important; border-collapse: collapse; }
                pre, code {
                  background: ${if (isDarkMode) "#2C2C2E" else "#F2F2F7"};
                  padding: 2px 6px;
                  border-radius: 6px;
                  overflow-x: auto;
                }
                blockquote {
                  border-left: 3px solid $mutedBorder;
                  margin: 12px 0;
                  padding-left: 12px;
                  opacity: 0.85;
                }
                hr { border: none; border-top: 1px solid $mutedBorder; }
              </style>
            </head>
            <body>
              $working
            </body>
            </html>
        """.trimIndent()

        return SanitizedResult(
            htmlDocument = wrapped,
            blockedItemsCount = blockedCount,
            remoteImagesCount = remoteImgCount
        )
    }

    fun countTrackers(rawHtml: String): Int {
        if (rawHtml.isBlank()) return 0
        return scriptRegex.findAll(rawHtml).count() +
            iframeRegex.findAll(rawHtml).count() +
            trackingPixelRegex.findAll(rawHtml).count() +
            remoteImgSrcRegex.findAll(rawHtml).count()
    }
}
