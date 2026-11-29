import type { ReactNode } from 'react'
import { StyleSheet, Text, View } from 'react-native'
import { cor, fonte, raio, sombra } from '../theme'

/** Cartão elevado com título (h2) e subtítulo opcional. */
export function Card({ titulo, subtitulo, children }: { titulo: string; subtitulo?: string; children: ReactNode }) {
  return (
    <View role="region" aria-label={titulo} style={st.card}>
      <View style={st.cabeca}>
        <Text role="heading" aria-level={2} style={st.titulo}>{titulo}</Text>
        {subtitulo ? <Text style={st.sub}>{subtitulo}</Text> : null}
      </View>
      {children}
    </View>
  )
}

const st = StyleSheet.create({
  card: { backgroundColor: cor.superficie, borderRadius: raio, borderWidth: 1, borderColor: cor.borda, padding: 24, gap: 16, boxShadow: sombra },
  cabeca: { gap: 2 },
  titulo: { fontFamily: fonte.titulo, fontSize: 24, fontWeight: '700', color: cor.tinta },
  sub: { fontFamily: fonte.corpo, fontSize: 14, color: cor.suave },
})
