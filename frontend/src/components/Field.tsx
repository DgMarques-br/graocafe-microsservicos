import { StyleSheet, Text, TextInput, View, type TextInputProps } from 'react-native'
import { cor, fonte } from '../theme'

/** Campo com rótulo visível; o rótulo também nomeia o input para leitores de tela. */
export function Field({ label, escuro, ...props }: { label: string; escuro?: boolean } & TextInputProps) {
  return (
    <View style={st.grupo}>
      <Text style={[st.label, escuro && st.labelEscuro]}>{label}</Text>
      <TextInput
        aria-label={label}
        placeholderTextColor="#6F7D77"
        autoComplete="off"
        spellCheck={false}
        style={st.input}
        {...props}
      />
    </View>
  )
}

const st = StyleSheet.create({
  grupo: { gap: 6, flexGrow: 1, minWidth: 160 },
  label: { fontFamily: fonte.corpo, fontSize: 13, fontWeight: '600', color: cor.suave },
  labelEscuro: { color: '#CFE0D9' },
  input: {
    minHeight: 46, borderWidth: 1, borderColor: cor.bordaInput, borderRadius: 10, paddingHorizontal: 14,
    backgroundColor: '#FFFFFF', color: cor.tinta, fontFamily: fonte.corpo, fontSize: 16, minWidth: 0,
  },
})
