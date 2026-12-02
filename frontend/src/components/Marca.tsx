import { StyleSheet, Text, View } from 'react-native'
import { cor, fonte } from '../theme'

/** Selo + nome da marca (h1). Usado na faixa do topo e na tela de login. */
export function Marca({ tag = 'Balcão · cardápio e pedidos' }: { tag?: string }) {
  return (
    <View style={st.marca}>
      <View style={st.selo} aria-hidden>
        <Text style={st.seloTxt}>GC</Text>
      </View>
      <View>
        <Text role="heading" aria-level={1} style={st.logo}>Grão Café</Text>
        <Text style={st.tag}>{tag}</Text>
      </View>
    </View>
  )
}

const st = StyleSheet.create({
  marca: { flexDirection: 'row', alignItems: 'center', gap: 14 },
  selo: { width: 52, height: 52, borderRadius: 26, borderWidth: 2, borderColor: cor.dourado, alignItems: 'center', justifyContent: 'center' },
  seloTxt: { fontFamily: fonte.titulo, fontSize: 20, fontWeight: '700', color: cor.dourado },
  logo: { fontFamily: fonte.titulo, fontSize: 30, fontWeight: '700', color: '#FFFFFF' },
  tag: { fontFamily: fonte.corpo, fontSize: 14, color: '#CFE0D9' },
})
