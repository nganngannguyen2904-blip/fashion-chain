// Cuộn mượt (Lenis) chạy chung nhịp với GSAP ScrollTrigger, kèm hai hiệu ứng: ảnh hero mở theo nếp gấp, ảnh sản phẩm mở dần khi cuộn tới.
// Khách bật "giảm chuyển động" thì tắt hết. Màn hình cảm ứng vẫn cuộn theo máy (mặc định của Lenis).
(() => {
    if (!window.gsap || !window.ScrollTrigger || !window.Lenis
        || matchMedia('(prefers-reduced-motion: reduce)').matches) return;
    gsap.registerPlugin(ScrollTrigger);

    const lenis = new Lenis({
        anchors: true,
        prevent: node => node.matches?.('.modal, .offcanvas, .dropdown-menu, .chat-panel, .fc-suggest-panel')
    });
    lenis.on('scroll', ScrollTrigger.update);
    gsap.ticker.add(time => lenis.raf(time * 1000));
    gsap.ticker.lagSmoothing(0);
    for (const type of ['modal', 'offcanvas']) {
        document.addEventListener(`show.bs.${type}`, () => lenis.stop());
        document.addEventListener(`hidden.bs.${type}`, () => lenis.start());
    }

    const hero = document.querySelector('.fc-hero-photo img');
    if (hero) gsap.fromTo(hero, { '--fold': '3%' }, { '--fold': '20%', duration: 1.3, ease: 'expo.out' });

    // Chỉ ảnh nằm dưới màn hình đầu tiên; ảnh luôn thấy được một phần nên không bao giờ có ô trống
    const below = gsap.utils.toArray('.product-grid .p-card-media, .cat-tile')
        .filter(el => el.getBoundingClientRect().top > innerHeight);
    gsap.set(below, { clipPath: 'inset(0% 0% 30% 0%)' });
    ScrollTrigger.batch(below, {
        start: 'top 92%',
        once: true,
        onEnter: els => gsap.to(els, { clipPath: 'inset(0% 0% 0% 0%)', duration: .8, ease: 'expo.out', stagger: .06, clearProps: 'clipPath' })
    });
})();
