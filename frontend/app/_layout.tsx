import { Stack } from 'expo-router'
import { useEffect } from 'react'
import { Platform } from 'react-native'
import { SessaoProvider } from '../src/hooks/useSessao'

// CSS global só da web: foco visível, transições curtas e respeito a "reduzir movimento".
const css = `
html, body { background: #F2F0EB; -webkit-tap-highlight-color: transparent; }
button, [role="button"], [role="radio"], input { touch-action: manipulation; }
:focus-visible { outline: 3px solid #00754A !important; outline-offset: 2px !important; }
:focus:not(:focus-visible) { outline: none !important; }
[role="button"], [role="radio"] { transition: background-color .15s ease, border-color .15s ease, transform .1s ease, box-shadow .15s ease; }
[role="heading"] { text-wrap: balance; }
@media (prefers-reduced-motion: reduce) { * { transition: none !important; animation: none !important; } }
`

export default function Layout() {
  useEffect(() => {
    if (Platform.OS === 'web') document.documentElement.lang = 'pt-BR'
  }, [])

  return (
    <SessaoProvider>
      {Platform.OS === 'web' && <style dangerouslySetInnerHTML={{ __html: css }} />}
      <Stack screenOptions={{ headerShown: false }} />
    </SessaoProvider>
  )
}
