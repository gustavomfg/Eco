package eco;

/** O que decide onde as pontas grudam: quem conhece tudo o que está no quadro. */
interface Cola {

    /** Onde esta ponta grudaria se fosse solta agora, ou null. */
    Ancora achar(Seta s, boolean fim);

    /** Destaca o alvo desta âncora. Com null, tira o destaque. */
    void realcar(Ancora a);
}
