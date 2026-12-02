import { Pressable, StyleSheet, Text, type PressableStateCallbackType } from 'react-native'
import { cor, fonte } from '../theme'

type Estado = PressableStateCallbackType & { hovered?: boolean }

type Variante = 'primario' | 'secundario' | 'contorno'

type Props = {
  label: string
  onPress: () => void
  variante?: Variante
  disabled?: boolean
  carregando?: boolean
  /** Texto enquanto `carregando`. */
  labelCarregando?: string
}

/** Botão em pílula. `contorno` é o secundário para faixas escuras. */
export function Button({ label, onPress, variante = 'primario', disabled, carregando, labelCarregando = 'Salvando…' }: Props) {
  const bloqueado = disabled || carregando
  return (
    <Pressable
      role="button"
      accessibilityState={{ disabled: !!bloqueado, busy: !!carregando }}
      disabled={bloqueado}
      onPress={onPress}
      style={(s) => {
        const { pressed, hovered } = s as Estado
        return [st.base, st[variante], hovered && st[`${variante}Hover` as const], pressed && st.pressed, bloqueado && st.off]
      }}
    >
      <Text style={[st.txt, st[`${variante}Txt` as const]]}>{carregando ? labelCarregando : label}</Text>
    </Pressable>
  )
}

const st = StyleSheet.create({
  base: { minHeight: 46, paddingHorizontal: 22, borderRadius: 999, alignItems: 'center', justifyContent: 'center', alignSelf: 'flex-start', cursor: 'pointer' },
  primario: { backgroundColor: cor.acao },
  primarioHover: { backgroundColor: cor.acaoHover },
  primarioTxt: { color: '#FFFFFF' },
  secundario: { backgroundColor: 'transparent', borderWidth: 1, borderColor: cor.acao },
  secundarioHover: { backgroundColor: cor.acaoFundo },
  secundarioTxt: { color: cor.acao },
  contorno: { backgroundColor: 'transparent', borderWidth: 1, borderColor: '#FFFFFF' },
  contornoHover: { backgroundColor: 'rgba(255,255,255,.14)' },
  contornoTxt: { color: '#FFFFFF' },
  pressed: { transform: [{ scale: 0.97 }] },
  off: { opacity: 0.5, cursor: 'auto' },
  txt: { fontFamily: fonte.corpo, fontSize: 15, fontWeight: '700', letterSpacing: 0.2 },
})
