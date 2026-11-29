import { ScrollView, StyleSheet, View } from 'react-native'
import { Banner } from '../src/components/Banner'
import { CardapioPanel } from '../src/components/CardapioPanel'
import { PedidosPanel } from '../src/components/PedidosPanel'
import { SessaoBar } from '../src/components/SessaoBar'
import { useGraoCafe } from '../src/hooks/useGraoCafe'
import { cor } from '../src/theme'

export default function Home() {
  const g = useGraoCafe()

  return (
    <ScrollView style={st.fundo} contentContainerStyle={st.pagina}>
      <SessaoBar atendente={g.atendente} onIniciar={g.iniciarSessao} onEncerrar={g.encerrarSessao} />

      <View role="main" style={st.conteudo}>
        {g.indisponivel && (
          <Banner
            tipo="indisponivel"
            titulo="Serviço temporariamente indisponível"
            texto={`${g.indisponivel} Tente novamente em instantes.`}
            acao={{ label: 'Tentar novamente', onPress: () => void g.recarregar() }}
          />
        )}
        {g.erro && (
          <Banner tipo="erro" titulo="Algo deu errado" texto={g.erro} acao={{ label: 'Fechar aviso', onPress: g.fecharErro }} />
        )}

        {/* Duas colunas no desktop, uma no celular: só layout flex, sem medir a tela em JS. */}
        <View style={st.colunas}>
          <View style={st.coluna}>
            <CardapioPanel itens={g.itens} cache={g.cache.itens} carregando={g.carregando} onCriar={g.criarItem} onInvalido={g.avisar} />
          </View>
          <View style={st.coluna}>
            <PedidosPanel
              itens={g.itens}
              pedidos={g.pedidos}
              cache={g.cache.pedidos}
              carregando={g.carregando}
              atendente={g.atendente}
              onCriar={g.criarPedido}
              onInvalido={g.avisar}
            />
          </View>
        </View>
      </View>
    </ScrollView>
  )
}

const st = StyleSheet.create({
  fundo: { flex: 1, backgroundColor: cor.fundo },
  pagina: { paddingBottom: 56 },
  conteudo: { width: '100%', maxWidth: 1152, alignSelf: 'center', padding: 16, paddingTop: 24, gap: 16 },
  colunas: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'flex-start', gap: 20 },
  coluna: { flexGrow: 1, flexShrink: 1, flexBasis: 440, minWidth: 0 },
})
