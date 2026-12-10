package com.example.service

import com.example.domain.model.DesignerAlignment
import com.example.domain.model.DesignerComponentType
import com.example.domain.model.MarketplaceItem
import com.example.domain.model.ProjectFormat
import com.example.domain.model.TemplateCategory
import com.example.domain.model.UiNode
import org.json.JSONArray
import org.json.JSONObject

object BundledTemplates {

  fun starterFilesForFormat(
    format: ProjectFormat,
    projectName: String,
    packageId: String,
  ): Map<String, String> {
    val cleanPkg = packageId.ifBlank { "com.appforge.sample" }
    val pkgPath = cleanPkg.replace('.', '/')
    return when (format) {
      ProjectFormat.ANDROID_KOTLIN_GRADLE ->
        mapOf(
          "settings.gradle.kts" to
            """
            rootProject.name = "$projectName"
            include(":app")
            """
              .trimIndent(),
          "build.gradle.kts" to
            """
            plugins {
              id("com.android.application") version "8.7.2" apply false
              id("org.jetbrains.kotlin.android") version "2.0.21" apply false
            }
            """
              .trimIndent(),
          "app/build.gradle.kts" to
            """
            plugins {
              id("com.android.application")
              id("org.jetbrains.kotlin.android")
            }

            android {
              namespace = "$cleanPkg"
              compileSdk = 35

              defaultConfig {
                applicationId = "$cleanPkg"
                minSdk = 24
                targetSdk = 35
                versionCode = 1
                versionName = "1.0.0"
              }
            }

            dependencies {
              implementation("androidx.core:core-ktx:1.15.0")
              implementation("androidx.activity:activity-compose:1.9.3")
              implementation("androidx.compose.material3:material3:1.3.1")
            }
            """
              .trimIndent(),
          "app/src/main/AndroidManifest.xml" to
            """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <application
                    android:allowBackup="true"
                    android:label="$projectName">
                    <activity
                        android:name=".MainActivity"
                        android:exported="true">
                        <intent-filter>
                            <action android:name="android.intent.action.MAIN" />
                            <category android:name="android.intent.category.LAUNCHER" />
                        </intent-filter>
                    </activity>
                </application>
            </manifest>
            """
              .trimIndent(),
          "app/src/main/java/$pkgPath/MainActivity.kt" to
            """
            package $cleanPkg

            import android.os.Bundle
            import androidx.activity.ComponentActivity
            import androidx.activity.compose.setContent
            import androidx.compose.foundation.layout.*
            import androidx.compose.material3.*
            import androidx.compose.runtime.*
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.unit.dp

            class MainActivity : ComponentActivity() {
              override fun onCreate(savedInstanceState: Bundle?) {
                super.onCreate(savedInstanceState)
                setContent {
                  MaterialTheme {
                    Surface(modifier = Modifier.fillMaxSize()) {
                      Column(modifier = Modifier.padding(24.dp)) {
                        Text(
                          text = "$projectName",
                          style = MaterialTheme.typography.headlineMedium,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                          text = "Built with APPFORGE X Kotlin Workspace",
                          style = MaterialTheme.typography.bodyMedium,
                        )
                      }
                    }
                  }
                }
              }
            }
            """
              .trimIndent(),
          "app/src/main/res/values/strings.xml" to
            """
            <resources>
                <string name="app_name">$projectName</string>
            </resources>
            """
              .trimIndent(),
        )

      ProjectFormat.ANDROID_JAVA_GRADLE ->
        mapOf(
          "settings.gradle" to "rootProject.name = '$projectName'\ninclude ':app'\n",
          "app/build.gradle" to
            """
            plugins {
                id 'com.android.application'
            }

            android {
                namespace '$cleanPkg'
                compileSdk 35

                defaultConfig {
                    applicationId "$cleanPkg"
                    minSdk 24
                    targetSdk 35
                    versionCode 1
                    versionName "1.0"
                }
            }

            dependencies {
                implementation 'androidx.appcompat:appcompat:1.7.0'
                implementation 'com.google.android.material:material:1.12.0'
            }
            """
              .trimIndent(),
          "app/src/main/AndroidManifest.xml" to
            """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <application android:label="$projectName">
                    <activity
                        android:name=".MainActivity"
                        android:exported="true">
                        <intent-filter>
                            <action android:name="android.intent.action.MAIN" />
                            <category android:name="android.intent.category.LAUNCHER" />
                        </intent-filter>
                    </activity>
                </application>
            </manifest>
            """
              .trimIndent(),
          "app/src/main/java/$pkgPath/MainActivity.java" to
            """
            package $cleanPkg;

            import android.app.Activity;
            import android.os.Bundle;
            import android.widget.TextView;

            public class MainActivity extends Activity {
                @Override
                protected void onCreate(Bundle savedInstanceState) {
                    super.onCreate(savedInstanceState);
                    TextView label = new TextView(this);
                    label.setText("$projectName");
                    setContentView(label);
                }
            }
            """
              .trimIndent(),
          "app/src/main/res/layout/activity_main.xml" to
            """
            <?xml version="1.0" encoding="utf-8"?>
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="match_parent"
                android:layout_height="match_parent"
                android:orientation="vertical"
                android:padding="20dp">
                <TextView
                    android:id="@+id/titleView"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="$projectName"
                    android:textSize="22sp" />
            </LinearLayout>
            """
              .trimIndent(),
        )

      ProjectFormat.ANDROID_XML_LAYOUT ->
        mapOf(
          "AndroidManifest.xml" to
            """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android"
                package="$cleanPkg">
                <application android:label="$projectName" />
            </manifest>
            """
              .trimIndent(),
          "res/layout/activity_main.xml" to
            """
            <?xml version="1.0" encoding="utf-8"?>
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="match_parent"
                android:layout_height="match_parent"
                android:background="#0D111A"
                android:orientation="vertical"
                android:padding="24dp">
                <TextView
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:text="$projectName"
                    android:textColor="#00E5FF"
                    android:textSize="24sp" />
            </LinearLayout>
            """
              .trimIndent(),
          "res/values/colors.xml" to
            """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <color name="accent_neon">#00E5FF</color>
                <color name="surface_dark">#0D111A</color>
            </resources>
            """
              .trimIndent(),
        )

      ProjectFormat.MIT_APP_INVENTOR_AIA, ProjectFormat.KODULAR_PROJECT -> {
        val safeName = projectName.replace(Regex("[^A-Za-z0-9_]"), "")
        val aiaFolder = pkgPath
        val theme = if (format == ProjectFormat.KODULAR_PROJECT) "AppTheme" else "Classic"
        mapOf(
          "youngandroidproject/project.properties" to
            """
            main=$cleanPkg.Screen1
            name=$safeName
            assets=../assets
            source=../src
            build=../build
            useslocation=False
            aname=$projectName
            theme=$theme
            """
              .trimIndent(),
          "src/$aiaFolder/Screen1.scm" to
            """
            #|
            ${'$'}JSON
            {"authURL":["appforge.local"],"YaVersion":"226","Source":"Form","Properties":{"${'$'}Name":"Screen1","${'$'}Type":"Form","${'$'}Version":"31","AppName":"$projectName","Title":"$projectName","Uuid":"0","${'$'}Components":[{"${'$'}Name":"LabelTitle","${'$'}Type":"Label","${'$'}Version":"5","Text":"Welcome to $projectName","Uuid":"101"},{"${'$'}Name":"ActionButton","${'$'}Type":"Button","${'$'}Version":"7","Text":"Launch Action","Uuid":"102"}]}}
            |#
            """
              .trimIndent(),
          "src/$aiaFolder/Screen1.bky" to
            """
            <xml xmlns="https://developers.google.com/blockly/xml">
              <block type="component_event" id="btn_click_1" x="20" y="20">
                <mutation component_type="Button" is_generic="false" instance_name="ActionButton" event_name="Click" />
                <field name="COMPONENT_SELECTOR">ActionButton</field>
              </block>
            </xml>
            """
              .trimIndent(),
        )
      }

      ProjectFormat.SKETCHWARE_PRO ->
        mapOf(
          "sketchware/project.json" to
            """
            {
              "app_name": "$projectName",
              "package_name": "$cleanPkg",
              "version_code": 1,
              "version_name": "1.0",
              "min_sdk": 21,
              "target_sdk": 34
            }
            """
              .trimIndent(),
          "app/src/main/java/$pkgPath/MainActivity.java" to
            """
            package $cleanPkg;

            import android.app.Activity;
            import android.os.Bundle;

            public class MainActivity extends Activity {
                @Override
                protected void onCreate(Bundle savedInstanceState) {
                    super.onCreate(savedInstanceState);
                }
            }
            """
              .trimIndent(),
          "app/src/main/res/layout/main.xml" to
            """
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="match_parent"
                android:layout_height="match_parent"
                android:orientation="vertical">
                <TextView
                    android:id="@+id/textview1"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="$projectName" />
            </LinearLayout>
            """
              .trimIndent(),
        )

      ProjectFormat.WEB_STATIC ->
        mapOf(
          "index.html" to
            """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <title>$projectName</title>
              <link rel="stylesheet" href="styles.css" />
            </head>
            <body>
              <main class="glass-shell">
                <span class="badge">APPFORGE X WEB</span>
                <h1>$projectName</h1>
                <p>Interactive web workspace running cleanly inside APPFORGE X.</p>
                <button id="pulseBtn">Run Interactive Check</button>
                <p id="statusText" class="status"></p>
              </main>
              <script src="app.js"></script>
            </body>
            </html>
            """
              .trimIndent(),
          "styles.css" to
            """
            :root {
              --bg: #0b0f17;
              --glass: rgba(255, 255, 255, 0.08);
              --accent: #00e5ff;
            }
            * { box-sizing: border-box; font-family: system-ui, sans-serif; }
            body {
              margin: 0;
              min-height: 100vh;
              display: grid;
              place-items: center;
              background: radial-gradient(circle at top right, #172554, var(--bg));
              color: #f8fafc;
              padding: 20px;
            }
            .glass-shell {
              width: min(100%, 460px);
              padding: 28px;
              border-radius: 22px;
              background: var(--glass);
              border: 1px solid rgba(255, 255, 255, 0.16);
              backdrop-filter: blur(16px);
            }
            .badge {
              font-size: 11px;
              letter-spacing: 0.12em;
              color: var(--accent);
              font-weight: 700;
            }
            button {
              margin-top: 12px;
              padding: 12px 18px;
              border-radius: 12px;
              border: none;
              background: var(--accent);
              color: #061018;
              font-weight: 700;
              cursor: pointer;
            }
            .status { margin-top: 14px; color: #34d399; font-size: 14px; }
            """
              .trimIndent(),
          "app.js" to
            """
            const btn = document.getElementById('pulseBtn');
            const statusText = document.getElementById('statusText');
            let count = 0;
            if (btn && statusText) {
              btn.addEventListener('click', () => {
                count += 1;
                statusText.textContent = `Runtime check passed (${'$'}{count}x) at ${'$'}{new Date().toLocaleTimeString()}`;
              });
            }
            """
              .trimIndent(),
        )

      ProjectFormat.WEB_REACT ->
        mapOf(
          "package.json" to
            """
            {
              "name": "${projectName.lowercase().replace(Regex("[^a-z0-9-]"), "-")}",
              "version": "1.0.0",
              "private": true,
              "scripts": {
                "dev": "vite",
                "build": "vite build"
              },
              "dependencies": {
                "react": "^19.0.0",
                "react-dom": "^19.0.0"
              }
            }
            """
              .trimIndent(),
          "index.html" to
            """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <title>$projectName</title>
            </head>
            <body style="margin:0;background:#0b0f17;color:#f1f5f9;font-family:system-ui;">
              <div id="root" style="padding:24px;">
                <h2 style="color:#00e5ff;">$projectName (React Workspace)</h2>
                <p>Edit <code>src/App.jsx</code> or package via Web Bundle Engine.</p>
              </div>
            </body>
            </html>
            """
              .trimIndent(),
          "src/App.jsx" to
            """
            import React, { useState } from 'react';

            export default function App() {
              const [count, setCount] = useState(0);
              return (
                <section style={{ padding: 24, borderRadius: 16, background: '#141b29' }}>
                  <h1>$projectName</h1>
                  <button onClick={() => setCount(c => c + 1)}>
                    Clicks: {count}
                  </button>
                </section>
              );
            }
            """
              .trimIndent(),
        )

      ProjectFormat.WEB_PWA ->
        mapOf(
          "index.html" to
            """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <meta name="theme-color" content="#00E5FF" />
              <link rel="manifest" href="manifest.json" />
              <title>$projectName PWA</title>
              <link rel="stylesheet" href="styles.css" />
            </head>
            <body>
              <main class="pwa-card">
                <h1>$projectName</h1>
                <p>Offline-ready Progressive Web App scaffold.</p>
                <button id="cacheBtn">Verify Offline Cache</button>
                <div id="out"></div>
              </main>
              <script src="app.js"></script>
            </body>
            </html>
            """
              .trimIndent(),
          "manifest.json" to
            """
            {
              "name": "$projectName",
              "short_name": "${projectName.take(12)}",
              "start_url": "./index.html",
              "display": "standalone",
              "background_color": "#0B0F17",
              "theme_color": "#00E5FF",
              "icons": [
                {
                  "src": "icon-192.png",
                  "sizes": "192x192",
                  "type": "image/png"
                }
              ]
            }
            """
              .trimIndent(),
          "sw.js" to
            """
            const CACHE_NAME = 'appforge-pwa-v1';
            const ASSETS = ['./', './index.html', './styles.css', './app.js', './manifest.json'];

            self.addEventListener('install', (event) => {
              event.waitUntil(caches.open(CACHE_NAME).then((cache) => cache.addAll(ASSETS)));
            });

            self.addEventListener('fetch', (event) => {
              event.respondWith(
                caches.match(event.request).then((res) => res || fetch(event.request))
              );
            });
            """
              .trimIndent(),
          "styles.css" to
            """
            body {
              margin: 0; min-height: 100vh; display: grid; place-items: center;
              background: #0b0f17; color: #e2e8f0; font-family: system-ui, sans-serif;
            }
            .pwa-card {
              padding: 24px; border-radius: 20px; background: #131b2c;
              border: 1px solid rgba(0, 229, 255, 0.35); max-width: 420px;
            }
            button {
              background: #00e5ff; color: #09111a; border: none; border-radius: 10px;
              padding: 10px 16px; font-weight: 700;
            }
            """
              .trimIndent(),
          "app.js" to
            """
            if ('serviceWorker' in navigator) {
              navigator.serviceWorker.register('./sw.js').catch(() => {});
            }
            document.getElementById('cacheBtn')?.addEventListener('click', () => {
              document.getElementById('out').textContent = 'Manifest & Service Worker configured.';
            });
            """
              .trimIndent(),
        )

      ProjectFormat.FLUTTER_DART ->
        mapOf(
          "pubspec.yaml" to
            """
            name: ${projectName.lowercase().replace(Regex("[^a-z0-9_]"), "_")}
            description: $projectName Flutter workspace
            version: 1.0.0+1
            environment:
              sdk: '>=3.4.0 <4.0.0'
            dependencies:
              flutter:
                sdk: flutter
            """
              .trimIndent(),
          "lib/main.dart" to
            """
            import 'package:flutter/material.dart';

            void main() => runApp(const AppForgeFlutterApp());

            class AppForgeFlutterApp extends StatelessWidget {
              const AppForgeFlutterApp({super.key});

              @override
              Widget build(BuildContext context) {
                return MaterialApp(
                  title: '$projectName',
                  theme: ThemeData.dark(),
                  home: const Scaffold(
                    body: Center(child: Text('$projectName')),
                  ),
                );
              }
            }
            """
              .trimIndent(),
        )

      ProjectFormat.DESKTOP_KMP ->
        mapOf(
          "build.gradle.kts" to
            """
            plugins {
              kotlin("jvm") version "2.0.21"
            }

            group = "$cleanPkg"
            version = "1.0.0"
            """
              .trimIndent(),
          "src/main/kotlin/Main.kt" to
            """
            package $cleanPkg

            fun main() {
              println("Launching $projectName Desktop Workspace")
            }
            """
              .trimIndent(),
        )

      ProjectFormat.GENERIC_SOURCE ->
        mapOf(
          "README.md" to "# $projectName\n\nManaged in APPFORGE X Universal Development Studio.\n",
          "config.yaml" to "name: $projectName\npackage: $cleanPkg\nversion: 1.0.0\n",
        )
    }
  }

  val bundledMarketplaceItems: List<MarketplaceItem> by lazy {
    listOf(
      MarketplaceItem(
        id = "tpl_android_glass_dash",
        title = "Neon Telemetry Dashboard",
        category = TemplateCategory.DASHBOARDS,
        description = "Jetpack Compose dashboard screen with metric cards, status pills, and action triggers.",
        targetFormat = ProjectFormat.ANDROID_KOTLIN_GRADLE,
        tags = listOf("Compose", "Material 3", "Dashboard"),
        isBundled = true,
        files =
          mapOf(
            "app/src/main/java/com/app/ui/TelemetryDashboard.kt" to
              """
              package com.app.ui

              import androidx.compose.foundation.layout.*
              import androidx.compose.material3.*
              import androidx.compose.runtime.Composable
              import androidx.compose.ui.Modifier
              import androidx.compose.ui.unit.dp

              @Composable
              fun TelemetryDashboard() {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  Text("System Telemetry", style = MaterialTheme.typography.headlineSmall)
                  ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                      Text("Build Pipeline", style = MaterialTheme.typography.labelMedium)
                      Text("99.4% Healthy", style = MaterialTheme.typography.titleLarge)
                    }
                  }
                }
              }
              """
                .trimIndent()
          ),
        designerNodes =
          listOf(
            UiNode(
              id = "dash_root",
              type = DesignerComponentType.CONTAINER,
              label = "Dashboard Root",
              paddingDp = 16,
              spacingDp = 12,
              children =
                listOf(
                  UiNode(
                    id = "dash_title",
                    type = DesignerComponentType.TEXT_LABEL,
                    label = "Title",
                    textValue = "System Telemetry",
                    fontSizeSp = 22,
                    accentColorHex = "#00E5FF",
                  ),
                  UiNode(
                    id = "dash_card",
                    type = DesignerComponentType.CARD,
                    label = "Metrics Card",
                    textValue = "Active Nodes: 12 • Latency 14ms",
                    cornerRadiusDp = 18,
                  ),
                  UiNode(
                    id = "dash_list",
                    type = DesignerComponentType.LIST_VIEW,
                    label = "Pipeline Feed",
                    textValue = "Gradle Check, Manifest Lint, Bundle Sign",
                  ),
                ),
            )
          ),
      ),
      MarketplaceItem(
        id = "tpl_login_neon",
        title = "Vault Auth Login Screen",
        category = TemplateCategory.LOGIN_SCREENS,
        description = "Clean responsive authentication card with email, password, and primary CTA.",
        targetFormat = ProjectFormat.ANDROID_KOTLIN_GRADLE,
        tags = listOf("Auth", "Form", "Mobile"),
        isBundled = true,
        files =
          mapOf(
            "app/src/main/java/com/app/ui/VaultLoginScreen.kt" to
              """
              package com.app.ui

              import androidx.compose.foundation.layout.*
              import androidx.compose.material3.*
              import androidx.compose.runtime.*
              import androidx.compose.ui.Modifier
              import androidx.compose.ui.unit.dp

              @Composable
              fun VaultLoginScreen(onSignIn: (String, String) -> Unit) {
                var email by remember { mutableStateOf("") }
                var password by remember { mutableStateOf("") }
                Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                  Text("Sign In", style = MaterialTheme.typography.headlineMedium)
                  Spacer(Modifier.height(16.dp))
                  OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                  Spacer(Modifier.height(10.dp))
                  OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth())
                  Spacer(Modifier.height(16.dp))
                  Button(onClick = { onSignIn(email, password) }, modifier = Modifier.fillMaxWidth()) { Text("Continue") }
                }
              }
              """
                .trimIndent()
          ),
        designerNodes =
          listOf(
            UiNode(
              id = "login_root",
              type = DesignerComponentType.CARD,
              label = "Auth Card",
              paddingDp = 20,
              spacingDp = 12,
              children =
                listOf(
                  UiNode(
                    id = "login_heading",
                    type = DesignerComponentType.TEXT_LABEL,
                    label = "Heading",
                    textValue = "Developer Portal",
                    fontSizeSp = 22,
                  ),
                  UiNode(
                    id = "login_email",
                    type = DesignerComponentType.TEXT_FIELD,
                    label = "Email Input",
                    hintValue = "dev@company.io",
                  ),
                  UiNode(
                    id = "login_pass",
                    type = DesignerComponentType.TEXT_FIELD,
                    label = "Password Input",
                    hintValue = "••••••••",
                  ),
                  UiNode(
                    id = "login_btn",
                    type = DesignerComponentType.BUTTON,
                    label = "Sign In Button",
                    textValue = "Authenticate",
                  ),
                ),
            )
          ),
      ),
      MarketplaceItem(
        id = "tpl_web_glass_landing",
        title = "Obsidian Glass Web Kit",
        category = TemplateCategory.WEB_TEMPLATES,
        description = "Responsive HTML5 + CSS3 glassmorphism landing page ready for Web Bundle packaging.",
        targetFormat = ProjectFormat.WEB_STATIC,
        tags = listOf("HTML5", "CSS3", "Glassmorphism"),
        isBundled = true,
        files =
          mapOf(
            "components/glass-hero.html" to
              """
              <section class="forge-hero">
                <div class="glass-panel">
                  <span class="chip">PRODUCTION READY</span>
                  <h2>Next-Gen Mobile Workspace</h2>
                  <p>Responsive frosted glass layout crafted for instant WebView preview.</p>
                  <a class="cta" href="#start">Deploy Bundle</a>
                </div>
              </section>
              """
                .trimIndent(),
            "components/glass-hero.css" to
              """
              .forge-hero { padding: 32px 16px; display: flex; justify-content: center; }
              .glass-panel {
                max-width: 520px; padding: 28px; border-radius: 24px;
                background: rgba(20, 28, 46, 0.72);
                border: 1px solid rgba(0, 229, 255, 0.3);
                color: #f1f5f9;
              }
              .cta { display: inline-block; margin-top: 14px; padding: 10px 18px; border-radius: 12px; background: #00e5ff; color: #05111a; text-decoration: none; font-weight: 700; }
              """
                .trimIndent(),
          ),
      ),
      MarketplaceItem(
        id = "tpl_nav_shell",
        title = "Adaptive Bottom & Rail Nav",
        category = TemplateCategory.NAVIGATION,
        description = "Material 3 navigation bar component that adapts to handheld and tablet screens.",
        targetFormat = ProjectFormat.ANDROID_KOTLIN_GRADLE,
        tags = listOf("Navigation", "Adaptive", "M3"),
        isBundled = true,
        files =
          mapOf(
            "app/src/main/java/com/app/ui/AdaptiveNavBar.kt" to
              """
              package com.app.ui

              import androidx.compose.material.icons.Icons
              import androidx.compose.material.icons.filled.Build
              import androidx.compose.material.icons.filled.Home
              import androidx.compose.material3.*
              import androidx.compose.runtime.Composable

              @Composable
              fun AdaptiveNavBar(selected: Int, onSelect: (Int) -> Unit) {
                NavigationBar {
                  NavigationBarItem(selected = selected == 0, onClick = { onSelect(0) }, icon = { Icon(Icons.Filled.Home, null) }, label = { Text("Home") })
                  NavigationBarItem(selected = selected == 1, onClick = { onSelect(1) }, icon = { Icon(Icons.Filled.Build, null) }, label = { Text("Build") })
                }
              }
              """
                .trimIndent()
          ),
        designerNodes =
          listOf(
            UiNode(
              id = "nav_bar_1",
              type = DesignerComponentType.NAV_BAR,
              label = "Navigation Bar",
              textValue = "Home | Projects | Engines | Settings",
            )
          ),
      ),
      MarketplaceItem(
        id = "tpl_settings_sheet",
        title = "Modular Settings Layout",
        category = TemplateCategory.SETTINGS_SCREENS,
        description = "Grouped preferences screen with switches, sliders, and storage summary card.",
        targetFormat = ProjectFormat.ANDROID_KOTLIN_GRADLE,
        tags = listOf("Settings", "Preferences", "Compose"),
        isBundled = true,
        files =
          mapOf(
            "app/src/main/java/com/app/ui/SettingsPanel.kt" to
              """
              package com.app.ui

              import androidx.compose.foundation.layout.*
              import androidx.compose.material3.*
              import androidx.compose.runtime.*
              import androidx.compose.ui.Modifier
              import androidx.compose.ui.unit.dp

              @Composable
              fun SettingsPanel() {
                var autosave by remember { mutableStateOf(true) }
                Column(modifier = Modifier.padding(16.dp)) {
                  ListItem(
                    headlineContent = { Text("Autosave Workspace") },
                    trailingContent = { Switch(checked = autosave, onCheckedChange = { autosave = it }) },
                  )
                }
              }
              """
                .trimIndent()
          ),
      ),
      MarketplaceItem(
        id = "tpl_glass_card",
        title = "Frosted Action Card",
        category = TemplateCategory.GLASSMORPHISM,
        description = "Translucent border-lit card component with high-contrast metadata badges.",
        targetFormat = ProjectFormat.ANDROID_KOTLIN_GRADLE,
        tags = listOf("Glass", "Card", "UI"),
        isBundled = true,
        files =
          mapOf(
            "app/src/main/java/com/app/ui/FrostedActionCard.kt" to
              """
              package com.app.ui

              import androidx.compose.foundation.BorderStroke
              import androidx.compose.foundation.layout.*
              import androidx.compose.foundation.shape.RoundedCornerShape
              import androidx.compose.material3.*
              import androidx.compose.runtime.Composable
              import androidx.compose.ui.Modifier
              import androidx.compose.ui.graphics.Color
              import androidx.compose.ui.unit.dp

              @Composable
              fun FrostedActionCard(title: String, subtitle: String, onAction: () -> Unit) {
                Surface(
                  shape = RoundedCornerShape(20.dp),
                  color = Color(0xCC161E2E),
                  border = BorderStroke(1.dp, Color(0x4400E5FF)),
                ) {
                  Column(modifier = Modifier.padding(16.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onAction) { Text("Inspect") }
                  }
                }
              }
              """
                .trimIndent()
          ),
      ),
      MarketplaceItem(
        id = "tpl_material_xml_form",
        title = "Material Form XML Layout",
        category = TemplateCategory.MATERIAL_DESIGN,
        description = "Android XML form screen with TextInputLayout-ready fields and action footer.",
        targetFormat = ProjectFormat.ANDROID_XML_LAYOUT,
        tags = listOf("XML", "Material", "Form"),
        isBundled = true,
        files =
          mapOf(
            "res/layout/layout_material_form.xml" to
              """
              <?xml version="1.0" encoding="utf-8"?>
              <ScrollView xmlns:android="http://schemas.android.com/apk/res/android"
                  android:layout_width="match_parent"
                  android:layout_height="match_parent">
                  <LinearLayout
                      android:layout_width="match_parent"
                      android:layout_height="wrap_content"
                      android:orientation="vertical"
                      android:padding="20dp">
                      <EditText
                          android:id="@+id/inputProjectTitle"
                          android:layout_width="match_parent"
                          android:layout_height="wrap_content"
                          android:hint="Project Title" />
                      <Button
                          android:id="@+id/btnSaveForm"
                          android:layout_width="match_parent"
                          android:layout_height="wrap_content"
                          android:text="Save Entry" />
                  </LinearLayout>
              </ScrollView>
              """
                .trimIndent()
          ),
      ),
      MarketplaceItem(
        id = "tpl_android_ui_pack",
        title = "Android Dialog & List Pack",
        category = TemplateCategory.ANDROID_UI,
        description = "Reusable Compose confirmation dialog and selectable list row components.",
        targetFormat = ProjectFormat.ANDROID_KOTLIN_GRADLE,
        tags = listOf("Dialog", "List", "Compose"),
        isBundled = true,
        files =
          mapOf(
            "app/src/main/java/com/app/ui/DialogAndList.kt" to
              """
              package com.app.ui

              import androidx.compose.material3.*
              import androidx.compose.runtime.Composable

              @Composable
              fun ConfirmActionDialog(title: String, body: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
                AlertDialog(
                  onDismissRequest = onDismiss,
                  title = { Text(title) },
                  text = { Text(body) },
                  confirmButton = { Button(onClick = onConfirm) { Text("Confirm") } },
                  dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
                )
              }
              """
                .trimIndent()
          ),
      ),
    )
  }

  fun serializeFilesMap(files: Map<String, String>): String {
    val obj = JSONObject()
    files.forEach { (k, v) -> obj.put(k, v) }
    return obj.toString()
  }

  fun deserializeFilesMap(json: String): Map<String, String> {
    if (json.isBlank()) return emptyMap()
    return runCatching {
        val obj = JSONObject(json)
        val out = linkedMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          out[k] = obj.optString(k, "")
        }
        out
      }
      .getOrDefault(emptyMap())
  }

  fun serializeUiNodes(nodes: List<UiNode>): String {
    val arr = JSONArray()
    nodes.forEach { arr.put(nodeToJson(it)) }
    return arr.toString()
  }

  fun deserializeUiNodes(json: String): List<UiNode> {
    if (json.isBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(json)
        buildList {
          for (i in 0 until arr.length()) {
            add(jsonToNode(arr.getJSONObject(i)))
          }
        }
      }
      .getOrDefault(emptyList())
  }

  private fun nodeToJson(node: UiNode): JSONObject {
    val obj = JSONObject()
    obj.put("id", node.id)
    obj.put("type", node.type.name)
    obj.put("label", node.label)
    obj.put("textValue", node.textValue)
    obj.put("hintValue", node.hintValue)
    obj.put("paddingDp", node.paddingDp)
    obj.put("spacingDp", node.spacingDp)
    obj.put("cornerRadiusDp", node.cornerRadiusDp)
    obj.put("fontSizeSp", node.fontSizeSp)
    obj.put("alignment", node.alignment.name)
    obj.put("backgroundColorHex", node.backgroundColorHex)
    obj.put("textColorHex", node.textColorHex)
    obj.put("accentColorHex", node.accentColorHex)
    obj.put("elevationDp", node.elevationDp)
    val children = JSONArray()
    node.children.forEach { children.put(nodeToJson(it)) }
    obj.put("children", children)
    return obj
  }

  private fun jsonToNode(obj: JSONObject): UiNode {
    val childrenArr = obj.optJSONArray("children") ?: JSONArray()
    val children = buildList {
      for (i in 0 until childrenArr.length()) {
        add(jsonToNode(childrenArr.getJSONObject(i)))
      }
    }
    return UiNode(
      id = obj.optString("id"),
      type =
        DesignerComponentType.entries.firstOrNull { it.name == obj.optString("type") }
          ?: DesignerComponentType.CONTAINER,
      label = obj.optString("label", "Component"),
      textValue = obj.optString("textValue", ""),
      hintValue = obj.optString("hintValue", ""),
      paddingDp = obj.optInt("paddingDp", 12),
      spacingDp = obj.optInt("spacingDp", 8),
      cornerRadiusDp = obj.optInt("cornerRadiusDp", 16),
      fontSizeSp = obj.optInt("fontSizeSp", 15),
      alignment =
        DesignerAlignment.entries.firstOrNull { it.name == obj.optString("alignment") }
          ?: DesignerAlignment.STRETCH,
      backgroundColorHex = obj.optString("backgroundColorHex", "#1B2336"),
      textColorHex = obj.optString("textColorHex", "#F1F5F9"),
      accentColorHex = obj.optString("accentColorHex", "#00E5FF"),
      elevationDp = obj.optInt("elevationDp", 4),
      children = children,
    )
  }
}
