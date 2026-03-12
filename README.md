# Coupon Service - zarządzanie kuponami rabatowymi

## Jak odpalić?
docker compose up

## Kilka uwag
* plik .env dodany do repo celowo na potrzeby zadania, normalnie oczywiście byłby wykluczony


* tak samo z wartościami user/pass w ```application.yaml``` (w przypadku odpalania bez dockera)


* ```forward-headers-strategy: framework``` dodane z założeniem, że będzie jakieś proxy (np. loadbalancer), który odpowiednio nadpisuje IP klienta. W przeciwnym wypadku, IP może zostać spreparowane przez nagłówek (np. ```X-Forwarded-For```). Dzięki temu możemy też sobie lokalnie testować ręcznie endpoint przez dodanie headera z dowolnym IP w requeście.


* użycie kuponu wykonane jest przez operację atomową (w ```CouponRepository```)


* ```couponRepository.existsCouponByCode(code)``` oraz ```couponUsageRepository.existsCouponUsageByCouponAndUserId(coupon, userId)``` nie eliminują race condition, ale zakładam, że tworzenie kuponu oraz używanie jednego kuponu przez jednego użytkownika to nie są częste sytuacje - wybrałem czytelność. Gdyby jednak taka sytuacja się zdarzyła, to ograniczenia na bazie i tak na to nie pozwolą - unique ```code``` (dla encji Coupon) oraz unique ```coupon_id + user_id``` (dla encji CouponUsage).


* Podpięty jest swagger (```/swagger-ui/index.html```) i actuator (```/actuator/health```)


PS u mnie działa ;)