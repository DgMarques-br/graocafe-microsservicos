import { Pressable, StyleSheet, Text, type PressableStateCallbackType } from 'react-native'
import { cor, fonte } from '../theme'

type Estado = PressableStateCallbackType & { hovered?: boolean }

/** Opção de escolha única (role radio), usada em categoria. */
export function Chip({ label, selecionado, onPress }: { label: string; selecionado: boolean; onPress: () => void }) {
  return (
    <Pressable
      role="radio"
      aria-checked={selecionado}
      onPress={onPress}
      style={(s) => [st.chip, selecionado && st.on, (s as Estado).hovered && !selecionado && st.hover]}
    >
      <Text style={[st.txt, selecionado && st.txtOn]}>{label}</Text>
    </Pressable>
  )
}

const st = StyleSheet.create({
  chip: { minHeight: 44, paddingHorizontal: 16, borderRadius: 999, borderWidth: 1, borderColor: '#A8B3AE', backgroundColor: '#FFFFFF', alignItems: 'center', justifyContent: 'center', cursor: 'pointer' },
  hover: { borderColor: cor.acao, backgroundColor: cor.acaoFundo },
  on: { backgroundColor: cor.acao, borderColor: cor.acao },
  txt: { fontFamily: fonte.corpo, fontSize: 15, fontWeight: '600', color: cor.tinta },
  txtOn: { color: '#FFFFFF' },
})
