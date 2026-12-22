// Thông số chuyển động dùng chung cho các biểu đồ (spring, thời lượng, easing).
export const motionTokens = {
  spring: {
    smooth: { visualDuration: 0.45, bounce: 0 },
    morph: { visualDuration: 0.6, bounce: 0.1 },
    snappy: { visualDuration: 0.3, bounce: 0.15 },
  },
  duration: { instant: 0.12, fast: 0.18, standard: 0.28 },
  ease: { standard: [0.4, 0, 0.2, 1], enter: [0, 0, 0.2, 1] },
  blur: { soft: 6, subtle: 3 },
  stagger: { item: 0.04 },
};
