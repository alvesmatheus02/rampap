package br.com.sankhya.bhz.wms.acoes.model;

import br.com.sankhya.bhz.utils.ErroUtils;
import br.com.sankhya.bhz.utils.Utilitarios;
import br.com.sankhya.jape.core.JapeSession;
import br.com.sankhya.jape.vo.DynamicVO;
import br.com.sankhya.jape.wrapper.JapeFactory;
import br.com.sankhya.jape.wrapper.JapeWrapper;
import br.com.sankhya.jape.wrapper.fluid.FluidCreateVO;
import br.com.sankhya.modelcore.auth.AuthenticationInfo;
import br.com.sankhya.modelcore.comercial.centrais.NotaRemessaHelper;
import br.com.sankhya.modelcore.util.DynamicEntityNames;
import com.sankhya.util.TimeUtils;

import java.math.BigDecimal;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class geraMovTrans {

    public static BigDecimal geraCabecalho (BigDecimal nuNotaMod, BigDecimal codLocTrans, BigDecimal nunotaOrig, String confMov, String emiteNFE) throws Exception {

        JapeWrapper cabDAO = JapeFactory.dao(DynamicEntityNames.CABECALHO_NOTA);
        JapeWrapper iteDAO = JapeFactory.dao(DynamicEntityNames.ITEM_NOTA);
        JapeWrapper tpoDAO = JapeFactory.dao(DynamicEntityNames.TIPO_OPERACAO);

        DynamicVO cabModVO = cabDAO.findByPK(nuNotaMod);
        DynamicVO cabOrigVO = cabDAO.findByPK(nunotaOrig);

        DynamicVO tpoVO = tpoDAO.findByPK(cabModVO.asBigDecimalOrZero("CODTIPOPER"), Utilitarios.getDataMaxTipoOper(cabModVO.asBigDecimalOrZero("CODTIPOPER")));

        Collection <DynamicVO> iteOrigVO = iteDAO.find("NUNOTA = ?", nunotaOrig);

        BigDecimal nuNotaMov = BigDecimal.ZERO;
        BigDecimal codEmpNegoc = cabOrigVO.asBigDecimalOrZero("CODEMP");
        BigDecimal codEmpMov = cabOrigVO.asBigDecimalOrZero("CODEMP");
        BigDecimal codParc = cabOrigVO.asBigDecimalOrZero("CODPARC");
        String sucess = "S";

        try {
            Map<String, Object> alteracoes = new HashMap<>();
            alteracoes.put("CODPARC", codParc);
            alteracoes.put("CODEMPNEGOC", codEmpNegoc);
            alteracoes.put("NUMNOTA", cabOrigVO.asBigDecimalOrZero("NUMNOTA"));
            alteracoes.put("DTNEG", TimeUtils.getNow());
            alteracoes.put("DTENTSAI", TimeUtils.getNow());
            alteracoes.put("DTMOV", TimeUtils.getNow());
            alteracoes.put("HRENTSAI", TimeUtils.getNow());
            alteracoes.put("DHTIPOPER", tpoVO.asTimestamp("DHALTER"));
            alteracoes.put("SERIENOTA", " ");
            DynamicVO cabMov = Utilitarios.duplicaRegistroVO(cabModVO, "CabecalhoNota", alteracoes);

            nuNotaMov = cabMov.asBigDecimalOrZero("NUNOTA");

            geraMovTrans.insertItens(cabMov, iteOrigVO, tpoVO, codLocTrans);

        } catch (Exception e){
            e.printStackTrace();
            sucess = "N";
            ErroUtils.disparaErro(e.getMessage());
        } finally {
            if (sucess.equals("S")) {
                try {
                    try {
                        cabDAO.prepareToUpdateByPK(nunotaOrig)
                                .set("CODEMP", codEmpMov)
                                .set("CODEMPNEGOC", codEmpMov)
                                .update();

                        Utilitarios.totalizar(nuNotaMov);
                        Utilitarios.totalizar(nunotaOrig);
                        if (!tpoVO.asBigDecimalOrZero("ATUALFIN").equals(BigDecimal.ZERO)) {
                            Utilitarios.refazerFinanceiro(nuNotaMov);
                            Utilitarios.refazerFinanceiro(nunotaOrig);
                        }

                        if (confMov.equals("S")) {
                            JapeSession.SessionHandle hnd = null;
                            try {
                                Utilitarios.confirmarNota(nuNotaMov);
                                if (emiteNFE.equals("S")) {

                                    hnd = JapeSession.open();

                                    AuthenticationInfo auth = new AuthenticationInfo("SUP", BigDecimal.ZERO, BigDecimal.ZERO, 0);
                                    auth.makeCurrent();

                                    NotaRemessaHelper notaHelper = new NotaRemessaHelper();
                                    notaHelper.gerarLote(nuNotaMov);
                                    Utilitarios.gerarLote(nuNotaMov);
                                }
                            } catch (Exception e) {
                                e.printStackTrace();
                            } finally {
                                JapeSession.close(hnd);
                            }
                        }

                    }catch (Exception c) {
                        c.printStackTrace();
                        ErroUtils.disparaErro(c.getMessage());
                    }
                } catch (Exception ce) {
                    ce.printStackTrace();
                    ErroUtils.disparaErro(ce.getMessage());
                }
            }
        }

        return nuNotaMov;
    }

    public static void insertItens (DynamicVO cabMov, Collection <DynamicVO> iteOrigVO, DynamicVO tpoVO, BigDecimal codLocal) throws Exception {

        JapeWrapper paemDAO = JapeFactory.dao("ParceiroEmpresGrupoIcms");
        JapeWrapper proDAO = JapeFactory.dao(DynamicEntityNames.PRODUTO);

        String atualEstTop = tpoVO.asString("ATUALEST");
        String reserva = "N";
        BigDecimal atualEst = BigDecimal.ZERO;

        if (atualEstTop.equals("B")) {
            atualEst = BigDecimal.valueOf(-1);
        } else if (atualEstTop.equals("E")) {
            atualEst = BigDecimal.ONE;
        } else if (atualEstTop.equals("R")) {
            atualEst = BigDecimal.ONE;
            reserva = "S";
        }


        for (DynamicVO iteVO : iteOrigVO) {
            try {
                DynamicVO proVO = proDAO.findByPK(iteVO.asBigDecimalOrZero("CODPROD"));

                FluidCreateVO creITE = JapeFactory.dao(DynamicEntityNames.ITEM_NOTA).create();
                creITE.set("NUNOTA", cabMov.asBigDecimalOrZero("NUNOTA"));
                creITE.set("CODEMP", cabMov.asBigDecimalOrZero("CODEMP"));
                creITE.set("CODPROD", iteVO.asBigDecimalOrZero("CODPROD"));
                creITE.set("CODVOL", iteVO.asString("CODVOL"));
                creITE.set("QTDNEG", iteVO.asBigDecimalOrZero("QTDNEG"));
                if (proVO.asString("TIPCONTEST").equals("I") || proVO.asString("TIPCONTEST").equals("L")) {
                    creITE.set("CONTROLE", "EMTRANSITO");
                }
                creITE.set("ATUALESTOQUE", BigDecimal.ONE);
                creITE.set("RESERVA", reserva);
                creITE.set("CODLOCALORIG", codLocal != null ? codLocal : iteVO.asBigDecimalOrZero("CODLOCALORIG"));
                creITE.set("USOPROD", iteVO.asString("USOPROD"));
                creITE.set("VLRUNIT", iteVO.asBigDecimalOrZero("VLRUNIT"));
                creITE.set("VLRTOT", iteVO.asBigDecimalOrZero("VLRTOT"));

                DynamicVO itemCriado = creITE.save();

            } catch (Exception e) {
                e.printStackTrace();
                ErroUtils.disparaErro(e.getMessage());
            }
        }
    }
}
