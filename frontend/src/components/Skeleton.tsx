import { useEffect, useRef } from 'react'
import { AccessibilityInfo, Animated, Platform, StyleSheet, View } from 'react-native'

/** Linhas de carregamento. O pulso respeita "reduzir movimento". */
export function Skeleton({ linhas = 3 }: { linhas?: number }) {
  const opacidade = useRef(new Animated.Value(0.5)).current

  useEffect(() => {
    let loop: Animated.CompositeAnimation | undefined
    AccessibilityInfo.isReduceMotionEnabled().then((reduzir) => {
      if (reduzir) return
      loop = Animated.loop(
        Animated.sequence([
          Animated.timing(opacidade, { toValue: 1, duration: 800, useNativeDriver: Platform.OS !== 'web' }),
          Animated.timing(opacidade, { toValue: 0.5, duration: 800, useNativeDriver: Platform.OS !== 'web' }),
        ]),
      )
      loop.start()
    })
    return () => loop?.stop()
  }, [opacidade])

  return (
    <View aria-busy aria-label="Carregando…" style={st.lista}>
      {Array.from({ length: linhas }, (_, i) => (
        <Animated.View key={i} style={[st.linha, { opacity: opacidade, width: i % 2 ? '85%' : '100%' }]} />
      ))}
    </View>
  )
}

const st = StyleSheet.create({
  lista: { gap: 10 },
  linha: { height: 44, borderRadius: 8, backgroundColor: '#E4E0D6' },
})
