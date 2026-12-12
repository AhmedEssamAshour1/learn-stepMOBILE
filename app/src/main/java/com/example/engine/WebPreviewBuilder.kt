package com.example.engine

import com.example.model.Lesson
import com.example.model.TrackId

object WebPreviewBuilder {

    fun buildHtmlDocument(trackId: TrackId, code: String, lesson: Lesson): String {
        return when (trackId) {
            TrackId.HTML -> wrapHtmlLesson(code)
            TrackId.CSS -> wrapCssLesson(code)
            TrackId.JS -> wrapJsLesson(code)
            TrackId.ANGULAR -> wrapAngularPreview(code, lesson)
            TrackId.CSHARP, TrackId.DATABASE -> ""
        }
    }

    private fun wrapHtmlLesson(code: String): String {
        val trimmed = code.trim()
        if (trimmed.contains("<html", ignoreCase = true) || trimmed.contains("<!doctype", ignoreCase = true)) {
            val baseStyle = """
                <style>
                  body { font-family: sans-serif; padding: 14px; line-height: 1.65; color: #16261f; background: #f8fbf9; }
                  img { max-width: 100%; border-radius: 8px; }
                  table { border-collapse: collapse; width: 100%; }
                  th, td { border: 1px solid #c8d8ce; padding: 6px 8px; }
                </style>
            """.trimIndent()
            return if (trimmed.contains("</head>", ignoreCase = true)) {
                trimmed.replace("</head>", "$baseStyle</head>", ignoreCase = true)
            } else {
                baseStyle + trimmed
            }
        }
        return """
            <!doctype html>
            <html lang="ar" dir="rtl">
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1" />
              <style>
                body { font-family: sans-serif; padding: 14px; line-height: 1.65; color: #16261f; background: #f8fbf9; margin: 0; }
                h1, h2, h3 { color: #103b2c; margin-top: 0; }
                a { color: #0f766e; }
                button { background: #2bb07f; color: #fff; border: 0; border-radius: 8px; padding: 8px 14px; font-weight: bold; }
                table { border-collapse: collapse; width: 100%; }
                th, td { border: 1px solid #c8d8ce; padding: 6px 8px; }
              </style>
            </head>
            <body>
              $code
            </body>
            </html>
        """.trimIndent()
    }

    private fun wrapCssLesson(cssCode: String): String {
        return """
            <!doctype html>
            <html lang="ar" dir="rtl">
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1" />
              <style>
                body { font-family: sans-serif; padding: 14px; margin: 0; background: #eef5f0; color: #182b23; line-height: 1.6; }
                .card { background: #ffffff; border: 1px solid #d4e3da; border-radius: 14px; padding: 16px; box-shadow: 0 4px 12px rgba(0,0,0,0.06); }
                .card h1 { margin: 0 0 8px 0; font-size: 20px; }
                .card p { margin: 0 0 10px 0; color: #4a6358; }
                .box, .item { padding: 10px 14px; border-radius: 8px; background: #dff1e7; border: 1px solid #a9d6be; margin: 6px 0; }
                .container, .grid, .flex { display: flex; gap: 8px; flex-wrap: wrap; margin-top: 10px; }
                .btn, button { background: #2bb07f; color: #fff; border: 0; border-radius: 8px; padding: 8px 14px; font-weight: bold; }
              </style>
              <style id="learner-css">
                $cssCode
              </style>
            </head>
            <body>
              <article class="card">
                <span class="badge">معاينة CSS الحية</span>
                <h1>عنوان البطاقة التفاعلية</h1>
                <p>عدّل خصائص CSS في المحرر لترى الأثر البصري هنا مباشرة.</p>
                <div class="container flex grid">
                  <div class="box item">عنصر 1</div>
                  <div class="box item">عنصر 2</div>
                  <div class="box item">عنصر 3</div>
                </div>
                <div style="margin-top:12px;">
                  <button class="btn" type="button">زر تجريبي</button>
                  <a href="#preview" style="margin-right:10px;">رابط معاينة</a>
                </div>
              </article>
            </body>
            </html>
        """.trimIndent()
    }

    private fun wrapJsLesson(jsCode: String): String {
        val escapedForScript = jsCode.replace("</script>", "<\\/script>", ignoreCase = true)
        return """
            <!doctype html>
            <html lang="ar" dir="rtl">
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1" />
              <style>
                body { font-family: monospace; background: #0d1410; color: #e6f2eb; margin: 0; padding: 12px; font-size: 13px; }
                .header { font-family: sans-serif; color: #8ea89a; font-size: 12px; margin-bottom: 8px; display: flex; justify-content: space-between; }
                .line { padding: 6px 10px; margin-bottom: 6px; border-radius: 8px; background: #14201a; border-right: 3px solid #2bb07f; direction: ltr; text-align: left; white-space: pre-wrap; word-break: break-word; }
                .err { border-right-color: #f27474; color: #ffb4b4; background: #2c1515; }
                .empty { font-family: sans-serif; color: #8ea89a; font-size: 12.5px; }
                #sandbox-dom { margin-bottom: 10px; font-family: sans-serif; }
              </style>
            </head>
            <body>
              <div class="header"><span>مخرجات JavaScript (Console)</span><span>تشغيل فوري</span></div>
              <div id="sandbox-dom"></div>
              <div id="console-out"></div>
              <script>
                (function() {
                  var out = document.getElementById('console-out');
                  var count = 0;
                  function appendLine(text, isErr) {
                    count++;
                    var el = document.createElement('div');
                    el.className = isErr ? 'line err' : 'line';
                    el.textContent = text;
                    out.appendChild(el);
                  }
                  var formatArg = function(a) {
                    if (typeof a === 'object' && a !== null) {
                      try { return JSON.stringify(a); } catch (e) { return String(a); }
                    }
                    return String(a);
                  };
                  console.log = function() {
                    var parts = [];
                    for (var i = 0; i < arguments.length; i++) parts.push(formatArg(arguments[i]));
                    appendLine(parts.join(' '), false);
                  };
                  console.warn = console.log;
                  console.error = function() {
                    var parts = [];
                    for (var i = 0; i < arguments.length; i++) parts.push(formatArg(arguments[i]));
                    appendLine('Error: ' + parts.join(' '), true);
                  };
                  try {
                    $escapedForScript
                    if (count === 0) {
                      var info = document.createElement('div');
                      info.className = 'empty';
                      info.textContent = 'تم تنفيذ الكود بنجاح بدون مخرجات في Console.';
                      out.appendChild(info);
                    }
                  } catch (err) {
                    appendLine('Runtime Error: ' + (err && err.message ? err.message : String(err)), true);
                  }
                })();
              </script>
            </body>
            </html>
        """.trimIndent()
    }

    private fun wrapAngularPreview(code: String, lesson: Lesson): String {
        val safeCode = code
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

        val hasSignal = code.contains("signal(") || code.contains("computed(")
        val hasControlFlow = code.contains("@if") || code.contains("@for") || code.contains("@switch")
        val hasStandalone = code.contains("standalone: true") || code.contains("@Component")
        val badgeText = when {
            hasSignal -> "Angular 22 Signals Active"
            hasControlFlow -> "Modern @if / @for Flow"
            hasStandalone -> "Standalone Component"
            else -> "TypeScript / Angular 22"
        }

        // Extract signal values like `count = signal(3)` or `title = signal('سينما')`
        val signalMap = linkedMapOf<String, String>()
        Regex("""(\w+)\s*=\s*signal(?:<[^>]+>)?\s*\(\s*([^)]+)\s*\)""").findAll(code).forEach { m ->
            val key = m.groupValues[1].trim()
            val rawVal = m.groupValues[2].trim().trim('\'', '"', '`')
            signalMap[key] = rawVal
        }
        // Extract plain class properties like `title = 'سينما خطوة';`
        Regex("""^\s*(?:readonly\s+|public\s+|protected\s+)?(\w+)\s*(?::\s*[^=]+)?=\s*(['"`][^'"`]+['"`]|\d+|true|false)\s*;?""", RegexOption.MULTILINE)
            .findAll(code)
            .forEach { m ->
                val key = m.groupValues[1].trim()
                if (key !in signalMap && key != "template" && key != "selector") {
                    signalMap[key] = m.groupValues[2].trim().trim('\'', '"', '`')
                }
            }

        // Extract inline template from @Component({ template: `...` }) or direct HTML template
        val templateMatch = Regex("""template\s*:\s*`([\s\S]*?)`""").find(code)
            ?: Regex("""template\s*:\s*'([\s\S]*?)'""").find(code)
        val rawTemplate = templateMatch?.groupValues?.get(1)?.trim()
            ?: if (lesson.fileName.endsWith(".html") || code.trimStart().startsWith("<") || code.contains("@if")) {
                code
            } else {
                ""
            }

        val renderedTemplateHtml = if (rawTemplate.isNotBlank()) {
            var html = rawTemplate
            // Resolve {{ prop() }} and {{ prop }}
            html = Regex("""\{\{\s*(\w+)\s*(?:\(\))?\s*\}\}""").replace(html) { m ->
                val name = m.groupValues[1]
                signalMap[name] ?: m.value
            }
            // Simplify @if (...) { ... } to show the active branch cleanly
            html = Regex("""@if\s*\([^)]*\)\s*\{([\s\S]*?)\}""").replace(html) { m ->
                "<div class=\"ng-flow-block\">${m.groupValues[1].trim()}</div>"
            }
            html = Regex("""@else\s*\{([\s\S]*?)\}""").replace(html) { "" }
            // Simplify @for (...) { ... }
            html = Regex("""@for\s*\([^)]*\)\s*\{([\s\S]*?)\}""").replace(html) { m ->
                "<div class=\"ng-flow-block\">${m.groupValues[1].trim()}</div>"
            }
            // Strip Angular event bindings so clicks can show visual feedback safely
            html = html.replace(Regex("""\(click\)\s*=\s*"[^"]*""""), """onclick="window.__ngPing(this)"""")
            html
        } else {
            ""
        }

        val signalChipsHtml = if (signalMap.isNotEmpty()) {
            signalMap.entries.joinToString("") { (k, v) ->
                val safeK = k.replace("<", "&lt;")
                val safeV = v.replace("<", "&lt;")
                """<div class="sig-chip"><span class="sig-k">$safeK()</span><span class="sig-v">$safeV</span></div>"""
            }
        } else {
            ""
        }

        return """
            <!doctype html>
            <html lang="ar" dir="rtl">
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1" />
              <style>
                body { font-family: sans-serif; background: #0d1712; color: #eaf4ee; margin: 0; padding: 12px; }
                .shell { background: #14241c; border: 1px solid #264233; border-radius: 14px; padding: 14px; }
                .top { display: flex; justify-content: space-between; align-items: center; gap: 8px; margin-bottom: 10px; }
                .pill { background: #1e3d2d; color: #bbf268; font-size: 11px; padding: 4px 10px; border-radius: 999px; font-weight: bold; }
                .file { color: #8fa89b; font-family: monospace; font-size: 11px; direction: ltr; }
                .stage { background: #f8fbf9; color: #16261f; border-radius: 12px; padding: 14px; margin-bottom: 10px; line-height: 1.6; }
                .stage h1, .stage h2, .stage h3 { margin: 0 0 8px; color: #103b2c; }
                .stage button { background: #2bb07f; color: #fff; border: 0; border-radius: 8px; padding: 8px 14px; font-weight: bold; cursor: pointer; }
                .ng-flow-block { border-right: 3px solid #2bb07f; padding-right: 8px; margin: 6px 0; }
                .signals { display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 10px; direction: ltr; }
                .sig-chip { background: #0f1c16; border: 1px solid #284637; border-radius: 8px; padding: 4px 8px; font-family: monospace; font-size: 11.5px; display: inline-flex; gap: 6px; }
                .sig-k { color: #5eead4; font-weight: bold; }
                .sig-v { color: #bbf268; }
                details { margin-top: 6px; }
                summary { cursor: pointer; color: #8fa89b; font-size: 12px; }
                pre { background: #0b120e; border: 1px solid #21372b; border-radius: 10px; padding: 10px; direction: ltr; text-align: left; overflow-x: auto; font-size: 11.5px; color: #cbead7; margin: 8px 0 0; white-space: pre-wrap; }
                #ng-toast { font-size: 11.5px; color: #bbf268; margin-top: 6px; min-height: 16px; }
              </style>
            </head>
            <body>
              <div class="shell">
                <div class="top">
                  <span class="pill">$badgeText</span>
                  <span class="file">${lesson.fileName}</span>
                </div>
                ${if (signalChipsHtml.isNotEmpty()) """<div class="signals">$signalChipsHtml</div>""" else ""}
                ${if (renderedTemplateHtml.isNotBlank()) """<div class="stage">$renderedTemplateHtml</div><div id="ng-toast"></div>""" else ""}
                <details ${if (renderedTemplateHtml.isBlank()) "open" else ""}>
                  <summary>عرض كود وحدة Angular 22</summary>
                  <pre>$safeCode</pre>
                </details>
              </div>
              <script>
                window.__ngPing = function(el) {
                  var t = document.getElementById('ng-toast');
                  if (t) t.textContent = 'تم التقاط حدث النقر (click) داخل محاكي Angular 22 المحلي.';
                };
              </script>
            </body>
            </html>
        """.trimIndent()
    }
}
